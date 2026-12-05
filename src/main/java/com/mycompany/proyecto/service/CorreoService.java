package com.mycompany.proyecto.service;

import com.mycompany.proyecto.domain.Pedido;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

/**
 * HU15: correo de confirmación del pedido. El cuerpo es la plantilla
 * templates/correo/confirmacion.html y lleva adjunto el comprobante PDF (HU19).
 * Sale en el idioma que el cliente tenía seleccionado al comprar.
 *
 * Si el correo falla (sin configuración, sin internet, contraseña mala) la compra
 * NO se cancela: el pedido ya quedó guardado y el error solo se registra en el log.
 */
@Service
public class CorreoService {

    private static final Logger log = LoggerFactory.getLogger(CorreoService.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final TemplateEngine templateEngine;
    private final MessageSource messageSource;
    private final ComprobanteService comprobanteService;

    // La cuenta que envía es la misma con la que se inicia sesión en el servidor de correo
    @Value("${spring.mail.username:}")
    private String remitente;

    public CorreoService(ObjectProvider<JavaMailSender> mailSender,
                         TemplateEngine templateEngine,
                         MessageSource messageSource,
                         ComprobanteService comprobanteService) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.messageSource = messageSource;
        this.comprobanteService = comprobanteService;
    }

    /** Devuelve true si el correo se envió. */
    public boolean enviarConfirmacionPedido(Pedido pedido, Locale locale) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null || remitente == null || remitente.isBlank()) {
            log.warn("Correo de confirmación del pedido {} no enviado: falta configurar MAIL_USERNAME y MAIL_PASSWORD",
                    pedido.getId());
            return false;
        }
        try {
            Context contexto = new Context(locale);
            contexto.setVariable("pedido", pedido);
            String cuerpo = templateEngine.process("correo/confirmacion", contexto);

            MimeMessage mensaje = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
            helper.setFrom(remitente);
            helper.setTo(pedido.getUsuario().getCorreo());
            helper.setSubject(messageSource.getMessage("correo.asunto",
                    new Object[] {pedido.getId()}, locale));
            helper.setText(cuerpo, true);
            helper.addAttachment("comprobante-pedido-" + pedido.getId() + ".pdf",
                    new ByteArrayResource(comprobanteService.generarPdf(pedido, locale)),
                    "application/pdf");

            sender.send(mensaje);
            log.info("Correo de confirmación del pedido {} enviado a {}", pedido.getId(),
                    pedido.getUsuario().getCorreo());
            return true;
        } catch (MessagingException | RuntimeException e) { // RuntimeException incluye MailException de Spring
            log.error("No se pudo enviar el correo de confirmación del pedido {}: {}",
                    pedido.getId(), e.getMessage());
            return false;
        }
    }
}
