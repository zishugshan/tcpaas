package com.imscpaas.sms.util;

import com.imscpaas.sms.exception.InvalidPhoneNumberException;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class PhoneNumberUtil {

    private static final Pattern E164_PATTERN = Pattern.compile("^\\+?[1-9]\\d{6,14}$");
    private static final Pattern ALPHANUMERIC_SENDER = Pattern.compile("^[A-Za-z0-9]{1,11}$");
    private static final Pattern SHORTCODE = Pattern.compile("^\\d{3,8}$");

    public String formatToE164(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new InvalidPhoneNumberException("", "Phone number cannot be empty");
        }

        String cleaned = phoneNumber.replaceAll("[^\\d+]", "");

        if (cleaned.startsWith("+")) {
            if (E164_PATTERN.matcher(cleaned).matches()) {
                return cleaned;
            }
            throw new InvalidPhoneNumberException(phoneNumber, "Invalid E.164 format");
        }

        if (cleaned.startsWith("00")) {
            cleaned = "+" + cleaned.substring(2);
            if (E164_PATTERN.matcher(cleaned).matches()) {
                return cleaned;
            }
            throw new InvalidPhoneNumberException(phoneNumber, "Invalid international format");
        }

        if (cleaned.startsWith("0")) {
            cleaned = "+44" + cleaned.substring(1);
        } else if (cleaned.length() == 10 && cleaned.startsWith("7")) {
            cleaned = "+44" + cleaned;
        } else {
            cleaned = "+" + cleaned;
        }

        if (E164_PATTERN.matcher(cleaned).matches()) {
            return cleaned;
        }
        throw new InvalidPhoneNumberException(phoneNumber, "Unable to format to E.164");
    }

    public boolean isValidPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isBlank()) {
            return false;
        }
        String cleaned = phoneNumber.replaceAll("[^\\d+]", "");
        return E164_PATTERN.matcher(cleaned).matches();
    }

    public boolean isValidSenderId(String senderId) {
        if (senderId == null || senderId.isBlank()) {
            return false;
        }
        String cleaned = senderId.replaceAll("[^\\d+A-Za-z]", "");
        if (cleaned.startsWith("+")) {
            return E164_PATTERN.matcher(cleaned).matches();
        }
        return ALPHANUMERIC_SENDER.matcher(cleaned).matches() || SHORTCODE.matcher(cleaned).matches();
    }

    public String extractCountryCode(String phoneNumber) {
        if (!isValidPhoneNumber(phoneNumber)) {
            return null;
        }
        String e164 = formatToE164(phoneNumber).replaceAll("\\+", "");
        if (e164.startsWith("1")) return "1";
        if (e164.startsWith("44")) return "44";
        if (e164.startsWith("86")) return "86";
        if (e164.startsWith("91")) return "91";
        if (e164.startsWith("81")) return "81";
        if (e164.startsWith("82")) return "82";
        if (e164.startsWith("49")) return "49";
        if (e164.startsWith("33")) return "33";
        if (e164.startsWith("39")) return "39";
        if (e164.startsWith("7")) return "7";
        if (e164.startsWith("55")) return "55";
        if (e164.startsWith("61")) return "61";
        if (e164.startsWith("52")) return "52";
        if (e164.startsWith("34")) return "34";
        if (e164.startsWith("31")) return "31";
        if (e164.startsWith("46")) return "46";
        if (e164.startsWith("41")) return "41";
        if (e164.startsWith("971")) return "971";
        if (e164.startsWith("966")) return "966";
        if (e164.startsWith("965")) return "965";
        if (e164.startsWith("974")) return "974";
        if (e164.startsWith("973")) return "973";
        if (e164.startsWith("968")) return "968";
        if (e164.startsWith("20")) return "20";
        if (e164.startsWith("27")) return "27";
        if (e164.startsWith("234")) return "234";
        if (e164.startsWith("254")) return "254";
        if (e164.startsWith("233")) return "233";
        if (e164.startsWith("63")) return "63";
        if (e164.startsWith("62")) return "62";
        if (e164.startsWith("66")) return "66";
        if (e164.startsWith("84")) return "84";
        if (e164.startsWith("65")) return "65";
        if (e164.startsWith("60")) return "60";
        if (e164.startsWith("64")) return "64";
        if (e164.startsWith("47")) return "47";
        if (e164.startsWith("45")) return "45";
        if (e164.startsWith("358")) return "358";
        if (e164.startsWith("30")) return "30";
        if (e164.startsWith("351")) return "351";
        if (e164.startsWith("353")) return "353";
        if (e164.startsWith("48")) return "48";
        if (e164.startsWith("36")) return "36";
        if (e164.startsWith("420")) return "420";
        if (e164.startsWith("43")) return "43";
        if (e164.startsWith("32")) return "32";
        if (e164.startsWith("40")) return "40";
        return null;
    }
}
