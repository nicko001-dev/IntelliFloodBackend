package com.intelliflood.service;

import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber;
import com.intelliflood.config.IntelliFloodProperties;
import com.intelliflood.exception.BadRequestException;
import org.springframework.stereotype.Service;

@Service
public class PhoneService {

    private final PhoneNumberUtil util = PhoneNumberUtil.getInstance();
    private final IntelliFloodProperties props;

    public PhoneService(IntelliFloodProperties props) {
        this.props = props;
    }

    public String normalize(String rawPhone) {
        try {
            Phonenumber.PhoneNumber parsed = util.parse(rawPhone, props.getDefaultPhoneRegion());
            if (!util.isValidNumber(parsed)) {
                throw new BadRequestException("Numéro de téléphone invalide");
            }
            return util.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164);
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadRequestException("Numéro de téléphone invalide");
        }
    }
}
