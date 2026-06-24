package com.flashpay.application;

import com.flashpay.domain.model.Transfer;

/** Outbound port for turning a domain event into its serialized payload. */
public interface EventSerializer {
    String toJson(Transfer transfer);
}
