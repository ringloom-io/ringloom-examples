// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.ledger.sender;

import io.ringloom.examples.ledger.sbe.DepositDto;
import io.ringloom.examples.ledger.sbe.DepositEncoder;
import io.ringloom.framework.annotation.RingloomClient;
import io.ringloom.framework.annotation.RingloomRequest;

// tag::client[]
/** The generated client encodes the SBE DTO straight into the claimed ring slot. */
@RingloomClient(service = "ledger")
public interface LedgerClient {
    @RingloomRequest(templateId = DepositEncoder.TEMPLATE_ID)
    int deposit(DepositDto deposit);
}
// end::client[]
