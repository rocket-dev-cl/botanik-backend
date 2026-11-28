package cl.botanik;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de integracion: levantan la aplicacion completa (controladores,
 * seguridad, servicios y JPA) sobre H2 con los datos de la carga inicial, y
 * hacen solicitudes HTTP simuladas con MockMvc.
 *
 * Verifican lo que pide la pauta: CRUD funcionando, roles respetados y el
 * ciclo del JWT (generacion, verificacion y renovacion).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SeguridadIntegracionTest {

    private static final String API = "/api/v1";
    private static final String CLAVE = "botanik123";

    @Autowired
    private MockMvc mvc;

    private MvcResult login(String correo) throws Exception {
        return mvc.perform(post(API + "/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + correo + "\",\"contrasena\":\"" + CLAVE + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
    }

    private String token(String correo) throws Exception {
        String cuerpo = login(correo).getResponse().getContentAsString();
        int inicio = cuerpo.indexOf("\"tokenAcceso\":\"") + 15;
        return "Bearer " + cuerpo.substring(inicio, cuerpo.indexOf('"', inicio));
    }

    @Test
    @DisplayName("el catalogo es publico")
    void catalogoPublico() throws Exception {
        mvc.perform(get(API + "/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(46)))
                .andExpect(jsonPath("$[0].codigo").value("PL-001"));
    }

    @Test
    @DisplayName("login: devuelve JWT y deja la cookie de renovacion httpOnly")
    void loginCorrecto() throws Exception {
        mvc.perform(post(API + "/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"v.cortes@duoc.cl\",\"contrasena\":\"" + CLAVE + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoToken").value("Bearer"))
                .andExpect(jsonPath("$.usuario.tipo").value("vendedor"))
                .andExpect(jsonPath("$.usuario.contrasena").doesNotExist())
                .andExpect(cookie().httpOnly("botanik_renovacion", true));
    }

    @Test
    @DisplayName("login: contrasena incorrecta responde 401 con mensaje generico")
    void loginIncorrecto() throws Exception {
        mvc.perform(post(API + "/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"v.cortes@duoc.cl\",\"contrasena\":\"otra\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contrasena incorrectos."));
    }

    @Test
    @DisplayName("crear producto: 401 sin token, 403 vendedor, 400 datos invalidos con detalle por campo")
    void permisosAlCrearProducto() throws Exception {
        String producto = "{\"codigo\":\"PL-901\",\"nombre\":\"Prueba\",\"precio\":1000,\"stock\":3,"
                + "\"categoria\":\"plantas\",\"subcategoria\":\"interior\"}";

        mvc.perform(post(API + "/productos").contentType(MediaType.APPLICATION_JSON).content(producto))
                .andExpect(status().isUnauthorized());

        mvc.perform(post(API + "/productos").header("Authorization", token("v.cortes@duoc.cl"))
                        .contentType(MediaType.APPLICATION_JSON).content(producto))
                .andExpect(status().isForbidden());

        mvc.perform(post(API + "/productos").header("Authorization", token("camila.rojas@profesor.duoc.cl"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"PL-902\",\"nombre\":\"\",\"precio\":-5,\"stock\":1,"
                                + "\"categoria\":\"plantas\",\"subcategoria\":\"interior\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").value("Ingresa el nombre del producto."))
                .andExpect(jsonPath("$.errores.precio").exists());
    }

    @Test
    @DisplayName("CRUD de producto completo como administrador")
    void crudProducto() throws Exception {
        String admin = token("camila.rojas@profesor.duoc.cl");

        mvc.perform(post(API + "/productos").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"pl-950\",\"nombre\":\"Ficus\",\"precio\":9990,\"stock\":4,"
                                + "\"categoria\":\"plantas\",\"subcategoria\":\"interior\",\"etiquetas\":[\"arbol\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("PL-950"));

        mvc.perform(get(API + "/productos/PL-950"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.etiquetas[0]").value("arbol"));

        mvc.perform(delete(API + "/productos/PL-950").header("Authorization", admin))
                .andExpect(status().isNoContent());

        mvc.perform(get(API + "/productos/PL-950"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("boletas: el vendedor las ve, el cliente no")
    void boletasPorRol() throws Exception {
        mvc.perform(get(API + "/boletas").header("Authorization", token("v.cortes@duoc.cl")))
                .andExpect(status().isOk());

        mvc.perform(get(API + "/boletas").header("Authorization", token("josefa.navarro@gmail.com")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("un cliente ve su perfil pero no el de otro usuario")
    void perfilPropio() throws Exception {
        String cliente = token("josefa.navarro@gmail.com");

        mvc.perform(get(API + "/usuarios/176543213").header("Authorization", cliente))
                .andExpect(status().isOk());

        mvc.perform(get(API + "/usuarios/123456785").header("Authorization", cliente))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("un token falso se rechaza incluso en rutas publicas")
    void tokenFalso() throws Exception {
        mvc.perform(get(API + "/productos").header("Authorization", "Bearer eyJ.falso.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("El token no es valido."));
    }

    @Test
    @DisplayName("renovacion: rota la cookie y detecta la reutilizacion de una ya usada")
    void renovacionConRotacion() throws Exception {
        Cookie original = login("josefa.navarro@gmail.com").getResponse().getCookie("botanik_renovacion");
        assertNotNull(original);

        MvcResult renovado = mvc.perform(post(API + "/auth/renovar").cookie(original))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenAcceso").exists())
                .andReturn();
        Cookie nueva = renovado.getResponse().getCookie("botanik_renovacion");
        assertNotNull(nueva);

        // Alguien reutiliza la cookie vieja: se rechaza y se cierran todas las sesiones.
        mvc.perform(post(API + "/auth/renovar").cookie(original))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value(containsString("seguridad")));

        mvc.perform(post(API + "/auth/renovar").cookie(nueva))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("compra como invitado: el servidor calcula precios y descuento")
    void compraInvitado() throws Exception {
        mvc.perform(post(API + "/boletas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"apellidos\":\"Paz\",\"correo\":\"ana.paz@gmail.com\","
                                + "\"region\":\"13\",\"comuna\":\"13123\",\"direccion\":\"Los Crisantemos 123\","
                                + "\"cupon\":\"VERDE5000\",\"lineas\":[{\"codigo\":\"HR-002\",\"cantidad\":3}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numero").value(containsString("ORD-")))
                .andExpect(jsonPath("$.clienteRun").doesNotExist())
                .andExpect(jsonPath("$.descuento").value(5000));
    }
}
