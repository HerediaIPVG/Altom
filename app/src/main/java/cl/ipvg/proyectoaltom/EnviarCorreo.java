package cl.ipvg.proyectoaltom;


import java.util.Properties;
import java.util.concurrent.Executors;
import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class EnviarCorreo {

    // Correo oficial del taller desde donde saldrán los vouchers automáticamente
    private static final String CORREO_EMISOR = "empresanacional08@gmail.com";
    // La contraseña de aplicación de 16 dígitos de tu cuenta de Google
    private static final String CLAVE_APLICACION = "hsml fbhj cskf inkx";

    public static void enviar(String destinatario, String asunto, String cuerpo) {
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                Properties props = new Properties();
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.host", "smtp.gmail.com");
                props.put("mail.smtp.port", "587");

                Session session = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(CORREO_EMISOR, CLAVE_APLICACION);
                    }
                });

                Message message = new MimeMessage(session);
                message.setFrom(new InternetAddress(CORREO_EMISOR, "Taller ALTOM SpA"));
                message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinatario));
                message.setSubject(asunto);
                message.setText(cuerpo);

                Transport.send(message);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }
}