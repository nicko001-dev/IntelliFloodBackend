package com.intelliflood.transformer;

import com.intelliflood.dto.SubscriptionOut;
import com.intelliflood.entity.Subscriber;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR,
        uses = ZoneTransformer.class
)
public interface SubscriptionTransformer {

    static String maskPhone(String phone) {
        if (phone == null || phone.length() <= 6) return "***";
        return phone.substring(0, 4) + "***" + phone.substring(phone.length() - 3);
    }

    @Mapping(target = "phoneMasked", expression = "java(SubscriptionTransformer.maskPhone(s.getPhone()))")
    @Mapping(target = "token", expression = "java(includeToken ? s.getToken() : null)")
    @Mapping(target = "alreadySubscribed", source = "alreadySubscribed")
    SubscriptionOut toOut(Subscriber s, boolean includeToken, boolean alreadySubscribed);
}
