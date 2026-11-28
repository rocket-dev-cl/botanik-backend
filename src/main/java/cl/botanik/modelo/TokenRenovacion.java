package cl.botanik.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;

/**
 * Token de renovacion (refresh token).
 *
 * El token de acceso (JWT) dura 15 minutos y no se guarda en ninguna parte:
 * el servidor lo verifica con la firma. Este otro dura 7 dias y SI se guarda,
 * porque tiene que poder revocarse: al cerrar sesion, al rotarlo y si se
 * detecta que alguien reutiliza uno viejo.
 *
 * En la base no se guarda el token sino su hash SHA-256. Si la tabla se
 * filtrara, los valores no servirian para pedir tokens nuevos.
 */
@Entity
@Table(name = "token_renovacion")
public class TokenRenovacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hash_token", nullable = false, unique = true, length = 64)
    private String hashToken;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_run")
    private Usuario usuario;

    @Column(nullable = false)
    private Instant creado;

    @Column(nullable = false)
    private Instant expira;

    @Column(nullable = false)
    private boolean revocado;

    @Column(name = "revocado_en")
    private Instant revocadoEn;

    protected TokenRenovacion() {
    }

    public TokenRenovacion(String hashToken, Usuario usuario, Instant creado, Instant expira) {
        this.hashToken = hashToken;
        this.usuario = usuario;
        this.creado = creado;
        this.expira = expira;
    }

    public boolean vigente(Instant ahora) {
        return !revocado && ahora.isBefore(expira);
    }

    public void revocar() {
        if (!revocado) {
            this.revocado = true;
            this.revocadoEn = Instant.now();
        }
    }

    /**
     * Fue rotado hace muy poco: lo mas probable es otra pestana del mismo
     * navegador que pidio renovar al mismo tiempo, no un robo.
     */
    public boolean rotadoHaceMenosDe(Duration margen, Instant ahora) {
        return revocadoEn != null && revocadoEn.plus(margen).isAfter(ahora);
    }

    public Long getId() {
        return id;
    }

    public String getHashToken() {
        return hashToken;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public Instant getExpira() {
        return expira;
    }

    public boolean isRevocado() {
        return revocado;
    }
}
