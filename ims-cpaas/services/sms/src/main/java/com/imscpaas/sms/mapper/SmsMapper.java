package com.imscpaas.sms.mapper;

import com.imscpaas.sms.dto.*;
import com.imscpaas.sms.model.SmsCampaign;
import com.imscpaas.sms.model.SmsMessage;
import com.imscpaas.sms.model.SmsTemplate;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.WARN,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface SmsMapper {

    SmsMessageResponse toMessageResponse(SmsMessage message);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateMessageFromRequest(SendSmsRequest request, @MappingTarget SmsMessage message);

    DeliveryStatusResponse toDeliveryStatusResponse(SmsMessage message);

    IncomingMessageResponse toIncomingMessageResponse(SmsMessage message);

    TemplateResponse toTemplateResponse(SmsTemplate template);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "variablesCount", expression = "java(countVariables(request.getBody()))")
    SmsTemplate toTemplate(CreateTemplateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "variablesCount", expression = "java(request.getBody() != null ? countVariables(request.getBody()) : null)")
    void updateTemplateFromRequest(UpdateTemplateRequest request, @MappingTarget SmsTemplate template);

    CampaignResponse toCampaignResponse(SmsCampaign campaign);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "sentCount", ignore = true)
    @Mapping(target = "deliveredCount", ignore = true)
    @Mapping(target = "failedCount", ignore = true)
    @Mapping(target = "totalRecipients", ignore = true)
    @Mapping(target = "members", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    SmsCampaign toCampaign(CreateCampaignRequest request);

    SendSmsResponse toSendSmsResponse(SmsMessage message);

    ScheduleSmsResponse toScheduleSmsResponse(SmsMessage message);

    default int countVariables(String body) {
        if (body == null || body.isEmpty()) {
            return 0;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\{\\{([^}]+)}}").matcher(body);
        java.util.Set<String> vars = new java.util.HashSet<>();
        while (matcher.find()) {
            vars.add(matcher.group(1).trim());
        }
        return vars.size();
    }
}
