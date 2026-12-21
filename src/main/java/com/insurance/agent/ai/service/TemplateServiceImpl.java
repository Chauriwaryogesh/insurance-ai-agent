package com.insurance.agent.ai.service;

import java.io.ByteArrayOutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.insurance.agent.ai.clientInfo.ClientInformationImpl;
import com.insurance.agent.ai.constants.CommonConstants;
import com.insurance.agent.ai.dto.ChatPdfRequestDTO;
import com.insurance.agent.ai.dto.ChatPdfRequestDTO.ChatMessageItem;
import com.insurance.agent.ai.dto.ClientMasterResponseDTO;
import com.insurance.agent.ai.entity.TemplateEntity;
import com.insurance.agent.ai.exception.BusinessException;
import com.insurance.agent.ai.repository.ITemplateRepository;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.openhtmltopdf.svgsupport.BatikSVGDrawer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class TemplateServiceImpl implements ITemplateService {

	private static final String DEFAULT_VERSION = "v1";
	private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

	private final ITemplateRepository templateRepository;
	private final ClientInformationImpl clientInformationImpl;

	@Override
	public Map<String,Object> generatePdf(String templateCode, String templateType, String templateStatus, String userCode,
			String token, String userLanguage, String sourceSystem, ChatPdfRequestDTO request) {
		
		
		Map<String,Object> templateData= new HashMap<>();

		long start = System.currentTimeMillis();

		// 1. Load active HTML template from DB
		TemplateEntity template = templateRepository.findActiveTemplateByCodeAndTypeAndStatusAndVersion(templateCode,
				templateType, templateStatus, CommonConstants.N, DEFAULT_VERSION);
		if (template == null || template.getTemplateContent() == null || template.getTemplateContent().isBlank()) {
			throw new RuntimeException("Active PDF template not found for code=" + templateCode + ", type="
					+ templateType + ", status=" + templateStatus);
		}

		// 2. Fetch active client company details (DTO, not ResponseEntity)
		List<ClientMasterResponseDTO> activeClients = clientInformationImpl.getActiveClient(token, userCode);

		ClientMasterResponseDTO activeClient = activeClients.stream().filter(Objects::nonNull).findFirst()
				.filter(Objects::nonNull).orElse(null);

		if (activeClient == null) {
			throw new BusinessException("400", "ACTIVE_CLIENT_NO_RECORD", "No Active Clients Found");
		}

		// 3. Build chat message cards HTML matching agent.html visual style
		String chatCardsHtml = buildChatMessagesHtml(request.getMessages());

		// 4. Populate all {{PLACEHOLDERS}} in DB template
		String populatedXhtml = populateTemplate(template.getTemplateContent(), activeClient, request, userCode,
				chatCardsHtml);

		// 5. Render XHTML -> PDF byte[] via OpenHTMLToPDF
		byte[] pdfBytes = renderHtmlToPdf(populatedXhtml);
		log.info("[PDF-SERVICE] Generated PDF | templateCode={} | customer={} | messages={} | sizeBytes={} | time={}ms",
				templateCode, request.getCustomerNumber(),
				request.getMessages() != null ? request.getMessages().size() : 0, pdfBytes.length,
				(System.currentTimeMillis() - start));

		//setCompanyName
		templateData.put("COMPANY_NAME",activeClient.getCompanyName());

		templateData.put("PDF_DATA",pdfBytes);
		return templateData;
	}

	private String populateTemplate(String html, ClientMasterResponseDTO client, ChatPdfRequestDTO req, String userCode,
			String chatCardsHtml) {

		String companyName = client != null && hasText(client.getDisplayName()) ? client.getDisplayName()
				: (client != null && hasText(client.getCompanyName()) ? client.getCompanyName() : "Insurance Agent AI");
		String legalName = client != null && hasText(client.getLegalName()) ? client.getLegalName() : companyName;
		String regNo = client != null && hasText(client.getRegistrationNumber()) ? client.getRegistrationNumber() : "";
		String address = buildFullAddress(client);
		String email = client != null && hasText(client.getPrimaryContactEmail()) ? client.getPrimaryContactEmail()
				: "";
		String phone = client != null && hasText(client.getPrimaryContactPhone()) ? client.getPrimaryContactPhone()
				: "";
		String website = client != null && hasText(client.getWebsiteUrl()) ? client.getWebsiteUrl() : "";

		String logoBlock = buildLogoBlock(client, companyName);

		String exportedAt = hasText(req.getExportedAt()) ? req.getExportedAt()
				: LocalDateTime.now().format(DISPLAY_FMT);

		return html.replace("{{LOGO_BLOCK}}", logoBlock).replace("{{COMPANY_NAME}}", escapeHtml(companyName))
				.replace("{{LEGAL_NAME}}", escapeHtml(legalName)).replace("{{REGISTRATION_NUMBER}}", escapeHtml(regNo))
				.replace("{{OFFICE_ADDRESS}}", escapeHtml(address)).replace("{{COMPANY_EMAIL}}", escapeHtml(email))
				.replace("{{COMPANY_PHONE}}", escapeHtml(phone)).replace("{{COMPANY_WEBSITE}}", escapeHtml(website))
				.replace("{{CUSTOMER_NUMBER}}", escapeHtml(safe(req.getCustomerNumber())))
				.replace("{{USER_CODE}}", escapeHtml(safe(userCode)))
				.replace("{{SESSION_ID}}", escapeHtml(safe(req.getSessionId())))
				.replace("{{EXPORTED_AT}}", escapeHtml(exportedAt))
				.replace("{{MESSAGE_COUNT}}", String.valueOf(req.getMessages() != null ? req.getMessages().size() : 0))
				.replace("{{CHAT_MESSAGES_HTML}}", chatCardsHtml);
	}

	private String buildChatMessagesHtml(List<ChatMessageItem> messages) {
		if (messages == null || messages.isEmpty()) {
			return "<p class=\"empty-msg\">No conversation messages found.</p>";
		}

		StringBuilder sb = new StringBuilder();
		for (ChatMessageItem msg : messages) {

			if (msg == null || !hasText(msg.getContent())) {
				continue;
			}

			if ("assistant".equalsIgnoreCase(msg.getRole()) && ("connection-error".equalsIgnoreCase(msg.getModel())
					|| msg.getContent().startsWith("I apologize, I encountered an issue"))) {
				continue;
			}

			boolean isUser = "user".equalsIgnoreCase(msg.getRole());
			if (isUser) {
				sb.append("<div class=\"msg-row user-row\" style=\"page-break-after: avoid; break-after: avoid;\">")
						.append("<div class=\"user-bubble\">").append("<div class=\"role-tag user-tag\">You</div>")
						.append("<div class=\"msg-text\">").append(escapeHtml(msg.getContent()).replace("\n", "<br />"))
						.append("</div>").append("</div></div>");
			} else {
				String modelLabel = hasText(msg.getModel()) ? msg.getModel() : "gemini";
				String tokenPart = (msg.getTotalTokens() != null && msg.getTotalTokens() > 0)
						? " &#183; " + msg.getTotalTokens() + " tokens"
						: "";
				sb.append("<div class=\"msg-row ai-row\">").append("<div class=\"ai-card\">")
						.append("<div class=\"ai-card-top-bar\"></div>").append("<div class=\"ai-card-body\">")
						.append("<div class=\"ai-header\">")
						.append("<span class=\"role-tag ai-tag\">Insurance Agent AI</span>")
						.append("<span class=\"model-pill\">").append(escapeHtml(modelLabel)).append(tokenPart)
						.append("</span>").append("</div>").append("<div class=\"ai-content\">")
						.append(markdownToXhtml(msg.getContent())).append("</div>").append("</div></div></div>");
			}
		}
		return sb.toString();
	}

	private String markdownToXhtml(String markdown) {
		String[] lines = markdown.split("\\r?\\n");
		StringBuilder html = new StringBuilder();
		boolean inUl = false;
		boolean inOl = false;

		int i = 0;
		while (i < lines.length) {
			String line = lines[i].trim();
			if (line.isEmpty() || line.equals("---") || line.equals("***")) {
				if (inUl) {
					html.append("</ul>");
					inUl = false;
				}
				if (inOl) {
					html.append("</ol>");
					inOl = false;
				}
				i++;
				continue;
			}

			// Markdown table
			if (line.startsWith("|") && i + 1 < lines.length && lines[i + 1].trim().matches("^\\|[\\s:\\-|]+\\|$")) {
				if (inUl) {
					html.append("</ul>");
					inUl = false;
				}
				if (inOl) {
					html.append("</ol>");
					inOl = false;
				}
				String[] headers = line.substring(1, line.length() - 1).split("\\|");
				i += 2;
				html.append("<table class=\"md-table\"><thead><tr>");
				for (String h : headers) {
					html.append("<th>").append(formatInline(h.trim())).append("</th>");
				}
				html.append("</tr></thead><tbody>");
				while (i < lines.length && lines[i].trim().startsWith("|")) {
					String rowLine = lines[i].trim();
					String[] cells = rowLine.substring(1, rowLine.length() - 1).split("\\|");
					html.append("<tr>");
					for (String c : cells) {
						html.append("<td>").append(formatInline(c.trim())).append("</td>");
					}
					html.append("</tr>");
					i++;
				}
				html.append("</tbody></table>");
				continue;
			}

			// Headings
			Matcher hMatch = Pattern.compile("^#{1,4}\\s+(?:\\*\\*)?(.+?)(?:\\*\\*)?$").matcher(line);
			if (hMatch.matches()) {
				if (inUl) {
					html.append("</ul>");
					inUl = false;
				}
				if (inOl) {
					html.append("</ol>");
					inOl = false;
				}
				html.append("<h4 class=\"section-heading\">").append(formatInline(hMatch.group(1))).append("</h4>");
				i++;
				continue;
			}

			// Discrepancy callout
			if (line.toLowerCase().contains("if you notice any discrepancy")) {
				if (inUl) {
					html.append("</ul>");
					inUl = false;
				}
				if (inOl) {
					html.append("</ol>");
					inOl = false;
				}
				html.append("<div class=\"callout-amber\">").append(formatInline(line)).append("</div>");
				i++;
				continue;
			}

			// Numbered item
			Matcher olMatch = Pattern.compile("^(?:\\*\\*)?(\\d+)[.)]\\s+(.+)$").matcher(line);
			if (olMatch.matches()) {
				if (inUl) {
					html.append("</ul>");
					inUl = false;
				}
				if (!inOl) {
					html.append("<ol class=\"md-ol\">");
					inOl = true;
				}
				html.append("<li>").append(formatInline(olMatch.group(2).replaceAll("\\*\\*$", ""))).append("</li>");
				i++;
				continue;
			}

			// Bullet item
			Matcher ulMatch = Pattern.compile("^[-*•]\\s+(.+)$").matcher(line);
			if (ulMatch.matches()) {
				if (inOl) {
					html.append("</ol>");
					inOl = false;
				}
				if (!inUl) {
					html.append("<ul class=\"md-ul\">");
					inUl = true;
				}
				html.append("<li>").append(formatInline(ulMatch.group(1))).append("</li>");
				i++;
				continue;
			}

			if (inUl) {
				html.append("</ul>");
				inUl = false;
			}
			if (inOl) {
				html.append("</ol>");
				inOl = false;
			}
			html.append("<p class=\"md-p\">").append(formatInline(line)).append("</p>");
			i++;
		}

		if (inUl)
			html.append("</ul>");
		if (inOl)
			html.append("</ol>");
		return html.toString();
	}

	private String formatInline(String text) {
		String escaped = escapeHtml(text);
		escaped = escaped.replaceAll("\\*\\*(.+?)\\*\\*", "<strong>$1</strong>");
		escaped = escaped.replaceAll("`([^`]+)`", "<code class=\"inline-code\">$1</code>");
		return escaped;
	}

	private byte[] renderHtmlToPdf(String xhtml) {
		try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			PdfRendererBuilder builder = new PdfRendererBuilder();
			builder.useFastMode();
			builder.useSVGDrawer(new BatikSVGDrawer());
			builder.withHtmlContent(xhtml, null);
			builder.toStream(out);
			builder.run();
			return out.toByteArray();
		} catch (Exception e) {
			log.error("[PDF-SERVICE] Failed to render PDF", e);
			throw new RuntimeException("Failed to generate PDF: " + e.getMessage(), e);
		}
	}

	private String buildFullAddress(ClientMasterResponseDTO c) {
		if (c == null)
			return "";
		StringBuilder sb = new StringBuilder();
		if (hasText(c.getOfficeAddress()))
			sb.append(c.getOfficeAddress());
		else if (hasText(c.getRegisteredAddress()))
			sb.append(c.getRegisteredAddress());
		if (hasText(c.getCity()) && !sb.toString().contains(c.getCity()))
			sb.append(", ").append(c.getCity());
		if (hasText(c.getState()))
			sb.append(", ").append(c.getState());
		if (hasText(c.getPostalCode()))
			sb.append(" - ").append(c.getPostalCode());
		if (hasText(c.getCountry()))
			sb.append(", ").append(c.getCountry());
		return sb.toString();
	}

	private String escapeHtml(String s) {
		if (s == null)
			return "";
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'",
				"&#39;");
	}

	private String escapeAttr(String s) {
		if (s == null)
			return "";
		return s.replace("&", "&amp;").replace("\"", "&quot;");
	}

	private String safe(String s) {
		return s == null ? "" : s;
	}

	private boolean hasText(String s) {
		return s != null && !s.trim().isEmpty();
	}

	private String buildLogoBlock(ClientMasterResponseDTO client, String companyName) {
		if (client == null || !hasText(client.getLogoUrl())) {
			return "<div class=\"brand-title-fallback\">" + escapeHtml(companyName) + "</div>";
		}
		String logoUrl = client.getLogoUrl().trim();
		if (logoUrl.startsWith("data:image/svg+xml")) {
			int commaIdx = logoUrl.indexOf(',');
			if (commaIdx > 0) {
				String rawPayload = logoUrl.substring(commaIdx + 1);
				String svgMarkup = logoUrl.substring(0, commaIdx).contains(";base64")
						? new String(Base64.getDecoder().decode(rawPayload), StandardCharsets.UTF_8)
						: URLDecoder.decode(rawPayload, StandardCharsets.UTF_8);
				return "<div class=\"brand-logo-svg\">" + svgMarkup + "</div>";
			}
		}
		return "<img class=\"brand-logo\" src=\"" + escapeAttr(logoUrl) + "\" alt=\"" + escapeHtml(companyName)
				+ "\" />";
	}
}
