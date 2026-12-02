package com.intelliflood;

import com.intelliflood.dto.PointUpdate;
import com.intelliflood.dto.ZoneUpdate;
import com.intelliflood.entity.Alert;
import com.intelliflood.entity.MeasurementPoint;
import com.intelliflood.entity.Subscriber;
import com.intelliflood.entity.Zone;
import com.intelliflood.transformer.AlertTransformer;
import com.intelliflood.transformer.PointTransformer;
import com.intelliflood.transformer.SubscriptionTransformer;
import com.intelliflood.transformer.ZoneTransformer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class MapStructTransformersTest {

    @Autowired private ZoneTransformer zoneTransformer;
    @Autowired private PointTransformer pointTransformer;
    @Autowired private AlertTransformer alertTransformer;
    @Autowired private SubscriptionTransformer subscriptionTransformer;

    @Test
    void mapsNestedAlertAndMasksPhone() {
        Zone z = new Zone();
        z.setSlug("cocody-riviera");
        z.setName("Riviera");
        z.setCommune("Cocody");

        MeasurementPoint p = new MeasurementPoint();
        p.setCode("COC-001");
        p.setName("Canal Riviera");
        p.setZone(z);
        p.setCurrentLevel("rouge");

        Alert a = new Alert();
        a.setPoint(p);
        a.setLevel("rouge");
        a.setStatus("open");
        a.setReason("seuil dépassé");
        a.setCreatedAt(Instant.now());

        var alertOut = alertTransformer.toOut(a);
        assertEquals("COC-001", alertOut.pointCode());
        assertEquals("Riviera", alertOut.zoneName());
        assertEquals("Cocody", alertOut.commune());
        assertEquals("#E74C3C", alertOut.levelColor());

        Subscriber sub = new Subscriber();
        sub.setPhone("+2250707123456");
        sub.setZone(z);
        sub.setToken("secret-token");

        var maskedOnly = subscriptionTransformer.toOut(sub, false, true);
        assertEquals("+225***456", maskedOnly.phoneMasked());
        assertNull(maskedOnly.token());
        assertTrue(maskedOnly.alreadySubscribed());
    }

    @Test
    void partialUpdateIgnoresNullFields() {
        Zone z = new Zone();
        z.setSlug("cocody-riviera");
        z.setName("Riviera");
        z.setCommune("Cocody");
        zoneTransformer.updateEntity(new ZoneUpdate("Riviera 2", null, null, null), z);
        assertEquals("Riviera 2", z.getName());
        assertEquals("Cocody", z.getCommune());

        MeasurementPoint p = new MeasurementPoint();
        p.setName("Ancien");
        p.setOrangePct(50.0);
        pointTransformer.updateEntity(new PointUpdate("Nouveau", null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null), p);
        assertEquals("Nouveau", p.getName());
        assertEquals(50.0, p.getOrangePct());
    }
}
