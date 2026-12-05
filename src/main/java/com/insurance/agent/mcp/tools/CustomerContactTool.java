package com.insurance.agent.mcp.tools;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import com.insurance.agent.mcp.enums.ToolDomain;
import com.insurance.agent.mcp.logger.McpTokenSizeLogger;
import com.insurance.agent.mcp.model.AddressDTO;
import com.insurance.agent.mcp.model.ContactDTO;
import com.insurance.agent.mcp.model.CustomerDTO;
import com.insurance.agent.mcp.model.CustomerModelDTO.AddressItem;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerAddressesInfo;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerEmailInfo;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerEmergencyContactInfo;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerPhoneInfo;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerPrimaryAddressInfo;
import com.insurance.agent.mcp.model.CustomerModelDTO.CustomerSocialAndPreferenceInfo;
import com.insurance.agent.mcp.model.CustomerModelDTO.EmergencyContactEntry;
import com.insurance.agent.mcp.model.CustomerModelDTO.PhoneEntry;
import com.insurance.agent.mcp.model.CustomerModelDTO.SocialChannelEntry;
import com.insurance.agent.mcp.service.CustomerService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerContactTool implements AiAgentTools {

	private final CustomerService customerService;
	private final McpTokenSizeLogger tokenLogger;

	@Override
	public ToolDomain getDomain() {
		return ToolDomain.CUSTOMER_CONTACT;
	}

	@Tool(name = "getCustomerEmail", description = "Get customer primary and alternate email addresses.")
	public List<CustomerEmailInfo> getCustomerEmail(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerEmailInfo> result = raw.stream().map(c -> {
			List<ContactDTO> contacts = safeList(c.getContacts());
			List<String> contactEmails = contacts.stream().map(ContactDTO::getEmail).filter(this::hasText).distinct().toList();
			List<String> alternateEmails = contacts.stream().map(ContactDTO::getAlternateEmail).filter(this::hasText).distinct().toList();
			String primaryEmail = hasText(c.getEmail()) ? c.getEmail()
					: contacts.stream().filter(ContactDTO::isPrimaryContact).map(ContactDTO::getEmail)
							.filter(this::hasText).findFirst()
							.orElse(contactEmails.isEmpty() ? null : contactEmails.get(0));
			return new CustomerEmailInfo(c.getCustomerNumber(), primaryEmail,
					contactEmails.isEmpty() ? null : contactEmails,
					alternateEmails.isEmpty() ? null : alternateEmails);
		}).toList();
		return tokenLogger.logAndReturn("getCustomerEmail", start, raw, result);
	}

	@Tool(name = "getCustomerPhoneNumbers", description = "Get customer phone, mobile, country code, and WhatsApp numbers.")
	public List<CustomerPhoneInfo> getCustomerPhoneNumbers(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerPhoneInfo> result = raw.stream()
				.map(c -> new CustomerPhoneInfo(c.getCustomerNumber(),
						safeList(c.getContacts()).stream()
								.filter(ct -> hasText(ct.getPhoneNumber()) || hasText(ct.getWhatsAppNumber()))
								.map(ct -> new PhoneEntry(ct.getContactId(), ct.getPhoneCountryCode(),
										ct.getPhoneNumber(), ct.getWhatsAppNumber(), ct.isPrimaryContact()))
								.toList()))
				.toList();
		return tokenLogger.logAndReturn("getCustomerPhoneNumbers", start, raw, result);
	}

	@Tool(name = "getCustomerSocialAndPreferredContact", description = "Get preferred contact method and Instagram/Facebook handles.")
	public List<CustomerSocialAndPreferenceInfo> getCustomerSocialAndPreferredContact(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerSocialAndPreferenceInfo> result = raw.stream()
				.map(c -> new CustomerSocialAndPreferenceInfo(c.getCustomerNumber(),
						safeList(c.getContacts()).stream()
								.filter(ct -> hasText(ct.getPreferredContactMethod()) || hasText(ct.getInstagramId())
										|| hasText(ct.getFacebookId()))
								.map(ct -> new SocialChannelEntry(ct.getContactId(), ct.getPreferredContactMethod(),
										ct.getInstagramId(), ct.getFacebookId(), ct.isPrimaryContact()))
								.toList()))
				.toList();
		return tokenLogger.logAndReturn("getCustomerSocialAndPreferredContact", start, raw, result);
	}

	@Tool(name = "getCustomerEmergencyContact", description = "Get customer emergency contact name, phone, and email.")
	public List<CustomerEmergencyContactInfo> getCustomerEmergencyContact(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerEmergencyContactInfo> result = raw.stream()
				.map(c -> new CustomerEmergencyContactInfo(c.getCustomerNumber(),
						safeList(c.getContacts()).stream()
								.filter(ct -> hasText(ct.getEmergencyContactName())
										|| hasText(ct.getEmergencyContactPhone())
										|| hasText(ct.getEmergencyContactPhoneNumber())
										|| hasText(ct.getEmergencyContactEmailAddress()))
								.map(ct -> new EmergencyContactEntry(ct.getContactId(), ct.getEmergencyContactName(),
										ct.getEmergencyContactPhone(), ct.getEmergencyContactPhoneNumber(),
										ct.getEmergencyContactEmailAddress(), ct.isPrimaryContact()))
								.toList()))
				.toList();
		return tokenLogger.logAndReturn("getCustomerEmergencyContact", start, raw, result);
	}

	@Tool(name = "getCustomerPrimaryAddress", description = "Get customer primary residential address.")
	public List<CustomerPrimaryAddressInfo> getCustomerPrimaryAddress(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerPrimaryAddressInfo> result = raw.stream().map(c -> {
			List<AddressDTO> addresses = safeList(c.getAddress());
			AddressDTO primary = addresses.stream().filter(AddressDTO::isPrimaryAddress).findFirst()
					.orElse(addresses.isEmpty() ? null : addresses.get(0));
			return new CustomerPrimaryAddressInfo(c.getCustomerNumber(),
					primary == null ? null : toAddressItem(primary));
		}).toList();
		return tokenLogger.logAndReturn("getCustomerPrimaryAddress", start, raw, result);
	}

	@Tool(name = "getCustomerAllAddresses", description = "Get all saved addresses for the customer.")
	public List<CustomerAddressesInfo> getCustomerAllAddresses(
			@ToolParam(description = "Customer number") String customerNumber, ToolContext context) {

		long start = System.currentTimeMillis();
		List<CustomerDTO> raw = fetchByCustomerNumber(customerNumber, context);
		List<CustomerAddressesInfo> result = raw.stream().map(c -> new CustomerAddressesInfo(c.getCustomerNumber(),
				safeList(c.getAddress()).stream().map(this::toAddressItem).toList())).toList();
		return tokenLogger.logAndReturn("getCustomerAllAddresses", start, raw, result);
	}

	private List<CustomerDTO> fetchByCustomerNumber(String customerNumber, ToolContext context) {
		String token = context != null ? (String) context.getContext().get("token") : null;
		String userCode = context != null ? (String) context.getContext().get("userCode") : null;
		List<CustomerDTO> result = customerService.searchCustomer(sanitize(customerNumber), null, null, null, token, userCode);
		return result == null ? Collections.emptyList() : result;
	}

	private AddressItem toAddressItem(AddressDTO a) {
		return new AddressItem(a.getAddressId(), a.getAddressLine1(), a.getAddressLine2(), a.getAddressLine3(),
				a.getStreet(), a.getCity(), a.getState(), a.getZipCode(), a.getCountry(), a.isPrimaryAddress());
	}

	private String sanitize(String v) {
		if (v == null) return null;
		String t = v.trim();
		return (t.isEmpty() || "null".equalsIgnoreCase(t)) ? null : t;
	}

	private boolean hasText(String v) {
		return v != null && !v.trim().isEmpty();
	}

	private <T> List<T> safeList(List<T> list) {
		return list == null ? Collections.emptyList() : list.stream().filter(Objects::nonNull).toList();
	}
}