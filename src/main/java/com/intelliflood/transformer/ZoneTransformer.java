package com.intelliflood.transformer;

import com.intelliflood.dto.ZoneCreate;
import com.intelliflood.dto.ZoneOut;
import com.intelliflood.dto.ZoneUpdate;
import com.intelliflood.entity.Zone;
import org.mapstruct.*;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ZoneTransformer {

    ZoneOut toOut(Zone z);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "slug", source = "slug")
    Zone toEntity(ZoneCreate dto, String slug);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    void updateEntity(ZoneUpdate dto, @MappingTarget Zone entity);
}
