package com.intelliflood.transformer;

import com.intelliflood.dto.ReportIn;
import com.intelliflood.dto.ReportOut;
import com.intelliflood.entity.CitizenReport;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ReportTransformer {

    ReportOut toOut(CitizenReport r);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    CitizenReport toEntity(ReportIn dto);
}
