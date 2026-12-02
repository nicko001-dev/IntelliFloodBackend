package com.intelliflood.transformer;

import com.intelliflood.dto.AlertOut;
import com.intelliflood.entity.Alert;
import com.intelliflood.enums.AlertLevel;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR,
        imports = AlertLevel.class
)
public interface AlertTransformer {

    @Mapping(target = "pointId", source = "point.id")
    @Mapping(target = "pointCode", source = "point.code")
    @Mapping(target = "pointName", source = "point.name")
    @Mapping(target = "zoneId", source = "point.zone.id")
    @Mapping(target = "zoneName", source = "point.zone.name")
    @Mapping(target = "commune", source = "point.zone.commune")
    @Mapping(target = "levelColor", expression = "java(AlertLevel.fromValue(a.getLevel()).getColor())")
    AlertOut toOut(Alert a);
}
