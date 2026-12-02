package com.intelliflood.transformer;

import com.intelliflood.dto.NotificationLogOut;
import com.intelliflood.entity.NotificationLog;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface NotificationLogTransformer {
    NotificationLogOut toOut(NotificationLog n);
}
