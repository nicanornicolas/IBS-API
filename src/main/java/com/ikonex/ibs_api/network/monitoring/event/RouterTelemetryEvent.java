package com.ikonex.ibs_api.network.monitoring.event;

import com.ikonex.ibs_api.network.monitoring.entity.RouterHealthSnapshot;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class RouterTelemetryEvent extends ApplicationEvent {
    private final RouterHealthSnapshot snapshot;

    public RouterTelemetryEvent(Object source, RouterHealthSnapshot snapshot) {
        super(source);
        this.snapshot = snapshot;
    }
}
