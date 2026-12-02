package com.intelliflood.transformer;

import com.intelliflood.dto.MeasurementOut;
import com.intelliflood.entity.Measurement;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MeasurementTransformer {
    MeasurementOut toOut(Measurement m);
}
