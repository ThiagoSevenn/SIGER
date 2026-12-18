package br.com.siger.siger_api.service;

import br.com.siger.siger_api.enums.EnumParticipantParticipation;
import br.com.siger.siger_api.enums.EnumReminderType;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.Participant;
import br.com.siger.siger_api.model.Task;
import br.com.siger.siger_api.model.User;
import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private static final String LAYOUT_HEADER = """
            <!DOCTYPE html>
        <html lang="pt-BR">
        <body style="margin:0;padding:0;background:#f1f5f9;font-family:Arial,sans-serif;">
          <table width="100%" cellpadding="0" cellspacing="0" style="background:#f1f5f9;padding:32px 0;">
            <tr><td align="center">
              <table width="560" cellpadding="0" cellspacing="0"
                     style="background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;">

                <!-- Header -->
                <tr>
                  <td style="background:#1a2540;padding:24px 32px;">
                    <table cellpadding="0" cellspacing="0">
                      <tr>
                        <td style="background:#3b82f6;border-radius:8px;width:36px;height:36px;text-align:center;vertical-align:middle;">
                          <span style="font-size:20px;">📅</span>
                        </td>
                        <td style="padding-left:12px;">
                          <span style="font-size:18px;font-weight:bold;color:#ffffff;">SIGER</span>
                          <span style="font-size:12px;color:#94a3b8;padding-left:8px;">Sistema Inteligente de Gerenciamento de Reuniões</span>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>

                <!-- Body -->
                <tr>
                  <td style="padding:32px 32px 0;">
        """;

    private static final String LAYOUT_FOOTER = """
                  </td>
                </tr>

                <!-- Footer -->
                <tr>
                  <td style="border-top:1px solid #e2e8f0;padding:16px 32px;">
                    <p style="margin:0;font-size:12px;color:#94a3b8;text-align:center;line-height:1.6;">
                      Este email foi enviado automaticamente pelo <strong>SIGER</strong>.
                      Por favor, não responda diretamente a esta mensagem.
                    </p>
                  </td>
                </tr>

              </table>
            </td></tr>
          </table>
        </body>
        </html>
        """;

    @Value("${sendgrid.api-key}")
    private String apiKey;

    @Value("${sendgrid.email-from}")
    private String fromEmail;

    @Value("${app.backend-url}")
    private String baseLink;

    @Value("${app.frontend-url}")
    private String frontendLink;

    @Autowired
    private UserService userService;

    @Autowired
    private MeetingService meetingService;

    public void sendInvite(Long userId, Long participantId, Long meetingId) {

        User user = userService.findById(userId);
        Meeting meeting = meetingService.findById(meetingId);

        String body = greeting(user.getName())
                + title("Você foi convidado para uma reunião")
                + detailsCard(meeting)
                + paragraph("Por favor, confirme sua presença clicando em um dos botões abaixo. "
                        + "Sua resposta nos ajuda a organizar melhor a reunião.")
                + responseButtons(participantId);

        dispatch(user.getEmail(), "Confirmação de Presença", LAYOUT_HEADER + body + LAYOUT_FOOTER);
    }

    /**
     * Envia o lembrete de reunião (24h ou 1h antes).
     * Quem ainda não respondeu (TALVEZ) recebe os botões Sim/Não; quem já confirmou recebe apenas o aviso.
     *
     * @return true se o SendGrid aceitou o envio
     */
    public boolean sendReminder(Participant participant, EnumReminderType type) {

        User user = participant.getUser();
        Meeting meeting = participant.getMeeting();

        boolean pendingResponse = participant.getParticipation() == EnumParticipantParticipation.TALVEZ;

        String action = pendingResponse
                ? paragraph("Você ainda não confirmou sua presença. Por favor, responda clicando em um dos botões abaixo.")
                        + responseButtons(participant.getId())
                : paragraph("Sua presença está confirmada. Não se esqueça!")
                        + linkButton(frontendLink + "/reunioes/" + meeting.getId(), "Ver reunião");

        String body = greeting(user.getName())
                + title("Sua reunião começa em " + type.getDescription())
                + detailsCard(meeting)
                + action;

        String subject = "Lembrete: reunião em " + type.getDescription() + " - " + meeting.getTitle();

        return dispatch(user.getEmail(), subject, LAYOUT_HEADER + body + LAYOUT_FOOTER);
    }

    /**
     * Avisa o organizador que a reunião começa em 1 hora e nenhum participante confirmou presença.
     *
     * @param invited  participantes convidados (sem contar o organizador)
     * @param pending  quantos deles ainda não responderam
     * @param declined quantos recusaram
     * @return true se o SendGrid aceitou o envio
     */
    public boolean sendOrganizerNoConfirmationAlert(Meeting meeting, int invited, int pending, int declined) {

        User organizer = meeting.getUser();

        String summary = invited == 0
                ? "Nenhum participante foi convidado para esta reunião."
                : "Nenhum participante confirmou presença (" + pending + " sem resposta, " + declined + " recusaram).";

        String body = greeting(organizer.getName())
                + title("Nenhuma presença confirmada")
                + detailsCard(meeting)
                + paragraph("Sua reunião começa em 1 hora. " + summary
                        + " Acesse a reunião para cobrar os convidados, remarcar ou cancelar.")
                + linkButton(frontendLink + "/reunioes/" + meeting.getId(), "Ver reunião");

        String subject = "Alerta: nenhum participante confirmou - " + meeting.getTitle();

        return dispatch(organizer.getEmail(), subject, LAYOUT_HEADER + body + LAYOUT_FOOTER);
    }

    /**
     * Avisa o participante que a reunião foi cancelada. Sem botões de resposta.
     *
     * @return true se o SendGrid aceitou o envio
     */
    public boolean sendMeetingCancelled(User user, Meeting meeting) {

        String description = meeting.getDescription();
        String descriptionParagraph = description != null && !description.isBlank()
                ? paragraph("Descrição: " + description)
                : "";

        String body = greeting(user.getName())
                + title("Reunião cancelada")
                + detailsCard(meeting)
                + descriptionParagraph
                + paragraph("Esta reunião foi cancelada e não acontecerá na data prevista. "
                        + "Nenhuma ação é necessária da sua parte.");

        String subject = "Reunião cancelada - " + meeting.getTitle();

        return dispatch(user.getEmail(), subject, LAYOUT_HEADER + body + LAYOUT_FOOTER);
    }

    /**
     * Avisa o responsável que uma tarefa foi atribuída a ele.
     *
     * @return true se o SendGrid aceitou o envio
     */
    public boolean sendTaskAssigned(User assignee, Task task) {

        String body = greeting(assignee.getName())
                + title("Nova tarefa atribuída a você")
                + taskCard(task)
                + paragraph("Acesse o SIGER para ver os detalhes e acompanhar o andamento das suas tarefas.")
                + linkButton(frontendLink + "/tarefas", "Ver tarefas");

        String subject = "Nova tarefa atribuída - " + task.getTitle();

        return dispatch(assignee.getEmail(), subject, LAYOUT_HEADER + body + LAYOUT_FOOTER);
    }

    private String greeting(String userName) {
        return """
                <p style="margin:0 0 6px;font-size:13px;color:#64748b;">
                  Olá, <strong style="color:#0f172a;">%s</strong>
                </p>
                """.formatted(escape(userName));
    }

    private String title(String text) {
        return """
                <h2 style="margin:0 0 20px;font-size:22px;font-weight:600;color:#0f172a;line-height:1.3;">
                  %s
                </h2>
                """.formatted(escape(text));
    }

    private String paragraph(String text) {
        return """
                <p style="margin:0 0 20px;font-size:14px;color:#475569;line-height:1.6;">
                  %s
                </p>
                """.formatted(escape(text));
    }

    private String detailsCard(Meeting meeting) {
        String location = meeting.getLocation();
        String locationRow = location != null && !location.isBlank()
                ? "<tr><td colspan=\"2\" style=\"padding-top:12px;vertical-align:top;\"><p style=\"margin:0 0 2px;font-size:11px;color:#94a3b8;text-transform:uppercase;letter-spacing:0.5px;\">Local</p><p style=\"margin:0;font-size:14px;font-weight:600;color:#0f172a;\">" + escape(location) + "</p></td></tr>"
                : "";

        return """
                <table width="100%%" cellpadding="0" cellspacing="0"
                       style="background:#f8fafc;border-radius:8px;border:1px solid #e2e8f0;margin-bottom:24px;">
                  <tr>
                    <td style="padding:16px 20px;">
                      <table width="100%%" cellpadding="0" cellspacing="0">
                        <tr>
                          <td width="50%%" style="padding-bottom:12px;vertical-align:top;">
                            <p style="margin:0 0 2px;font-size:11px;color:#94a3b8;text-transform:uppercase;letter-spacing:0.5px;">Reunião</p>
                            <p style="margin:0;font-size:14px;font-weight:600;color:#0f172a;">%s</p>
                          </td>
                          <td width="50%%" style="padding-bottom:12px;vertical-align:top;">
                            <p style="margin:0 0 2px;font-size:11px;color:#94a3b8;text-transform:uppercase;letter-spacing:0.5px;">Organizado por</p>
                            <p style="margin:0;font-size:14px;font-weight:600;color:#0f172a;">%s</p>
                          </td>
                        </tr>
                        <tr>
                          <td width="50%%" style="vertical-align:top;">
                            <p style="margin:0 0 2px;font-size:11px;color:#94a3b8;text-transform:uppercase;letter-spacing:0.5px;">Data</p>
                            <p style="margin:0;font-size:14px;font-weight:600;color:#0f172a;">%s</p>
                          </td>
                          <td width="50%%" style="vertical-align:top;">
                            <p style="margin:0 0 2px;font-size:11px;color:#94a3b8;text-transform:uppercase;letter-spacing:0.5px;">Horário</p>
                            <p style="margin:0;font-size:14px;font-weight:600;color:#0f172a;">%s</p>
                          </td>
                        </tr>
                        %s
                      </table>
                    </td>
                  </tr>
                </table>
                """.formatted(
                escape(meeting.getTitle()),
                escape(meeting.getUser().getName()),
                meeting.getEstimatedMeetingDate().format(DATE_FORMAT),
                meeting.getEstimatedMeetingDate().format(TIME_FORMAT),
                locationRow);
    }

    private String taskCard(Task task) {
        String row = "<tr><td style=\"padding-top:12px;vertical-align:top;\"><p style=\"margin:0 0 2px;font-size:11px;color:#94a3b8;text-transform:uppercase;letter-spacing:0.5px;\">%s</p><p style=\"margin:0;font-size:14px;font-weight:600;color:#0f172a;\">%s</p></td></tr>";

        String dueDateRow = task.getDueDate() != null
                ? row.formatted("Prazo", task.getDueDate().format(DATE_FORMAT) + " às " + task.getDueDate().format(TIME_FORMAT))
                : "";
        String meetingRow = task.getMeeting() != null && task.getMeeting().getTitle() != null
                ? row.formatted("Reunião", escape(task.getMeeting().getTitle()))
                : "";
        String descriptionRow = task.getDescription() != null && !task.getDescription().isBlank()
                ? row.formatted("Descrição", escape(task.getDescription()))
                : "";

        return """
                <table width="100%%" cellpadding="0" cellspacing="0"
                       style="background:#f8fafc;border-radius:8px;border:1px solid #e2e8f0;margin-bottom:24px;">
                  <tr>
                    <td style="padding:16px 20px;">
                      <table width="100%%" cellpadding="0" cellspacing="0">
                        <tr>
                          <td style="vertical-align:top;">
                            <p style="margin:0 0 2px;font-size:11px;color:#94a3b8;text-transform:uppercase;letter-spacing:0.5px;">Tarefa</p>
                            <p style="margin:0;font-size:14px;font-weight:600;color:#0f172a;">%s</p>
                          </td>
                        </tr>
                        %s%s%s
                      </table>
                    </td>
                  </tr>
                </table>
                """.formatted(escape(task.getTitle()), descriptionRow, dueDateRow, meetingRow);
    }

    private String responseButtons(Long participantId) {
        String linkSim = baseLink + "/participant/confirmated/" + participantId + "/SIM";
        String linkNao = baseLink + "/participant/confirmated/" + participantId + "/NAO";

        return """
                <table width="100%%" cellpadding="0" cellspacing="0" style="margin-bottom:28px;">
                  <tr>
                    <td width="48%%" style="padding-right:8px;">
                      <a href="%s"
                         style="display:block;text-align:center;padding:13px 0;background:#16a34a;
                                color:#ffffff;font-size:14px;font-weight:600;text-decoration:none;
                                border-radius:8px;">
                        ✓ Sim, vou participar
                      </a>
                    </td>
                    <td width="4%%"></td>
                    <td width="48%%">
                      <a href="%s"
                         style="display:block;text-align:center;padding:13px 0;background:#dc2626;
                                color:#ffffff;font-size:14px;font-weight:600;text-decoration:none;
                                border-radius:8px;">
                        ✗ Não poderei participar
                      </a>
                    </td>
                  </tr>
                </table>
                """.formatted(linkSim, linkNao);
    }

    private String linkButton(String href, String label) {
        return """
                <table width="100%%" cellpadding="0" cellspacing="0" style="margin-bottom:28px;">
                  <tr>
                    <td>
                      <a href="%s"
                         style="display:block;text-align:center;padding:13px 0;background:#3b82f6;
                                color:#ffffff;font-size:14px;font-weight:600;text-decoration:none;
                                border-radius:8px;">
                        %s
                      </a>
                    </td>
                  </tr>
                </table>
                """.formatted(href, escape(label));
    }

    private String escape(String text) {
        return text == null ? "" : HtmlUtils.htmlEscape(text);
    }

    private boolean dispatch(String to, String subject, String html) {
        Email from = new Email(fromEmail);
        Content content = new Content("text/html", html);

        Mail mail = new Mail(from, subject, new Email(to), content);

        SendGrid sg = new SendGrid(apiKey);
        Request request = new Request();

        try {
            request.setMethod(Method.POST);
            request.setEndpoint("mail/send");
            request.setBody(mail.build());

            Response response = sg.api(request);

            log.info("Email enviado. Status: {}", response.getStatusCode());

            boolean accepted = response.getStatusCode() >= 200 && response.getStatusCode() < 300;
            if (!accepted) {
                log.warn("SendGrid recusou o envio para {}. Status: {} - {}", to, response.getStatusCode(), response.getBody());
            }
            return accepted;

        } catch (IOException e) {

            log.error("Erro ao enviar email para {}", to, e);
            return false;
        }
    }
}
