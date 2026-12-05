// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.ledger.sender;

import io.ringloom.examples.ledger.sbe.DepositDto;
import io.ringloom.framework.RingloomApplicationRunner;
import io.ringloom.framework.RingloomBootstrap;
import io.ringloom.framework.RingloomRuntime;
import io.ringloom.framework.annotation.RingloomApplication;
import io.ringloom.service.RingloomStatus;
import java.nio.file.Path;
import java.time.Duration;

/** Sends 25 deposits to each of 8 accounts, interleaved, then exits. */
@RingloomApplication(service = "deposit-sender")
public final class DepositSenderApp {
    private static final int ACCOUNTS = 8;

    public static void main(String[] args) throws Exception {
        Path config = Path.of(args.length > 0 ? args[0] : "config/deposit-sender.yaml");
        int perAccount = args.length > 1 ? Integer.parseInt(args[1]) : 25;
        try (RingloomApplicationRunner app = RingloomBootstrap.fromYaml(config).start()) {
            RingloomRuntime runtime = app.runtime();
            awaitService(runtime, "ledger", Duration.ofSeconds(10));
            LedgerClient ledger = runtime.generatedClient(LedgerClient.class);

            // tag::send[]
            DepositDto deposit = new DepositDto(); // one reusable DTO: no allocation per message
            int sent = 0;
            int failed = 0;
            for (int sequence = 1; sequence <= perAccount; sequence++) {
                for (long accountId = 1; accountId <= ACCOUNTS; accountId++) {
                    deposit.accountId(accountId);
                    deposit.sequence(sequence);
                    deposit.amountCents(100 * accountId);
                    if (ledger.deposit(deposit) == RingloomStatus.OK) {
                        sent++;
                    } else {
                        failed++;
                    }
                }
            }
            System.out.printf("deposit-sender: accounts=%d sent=%d failed=%d%n", ACCOUNTS, sent, failed);
            // end::send[]
            if (failed > 0) {
                System.exit(1);
            }
        }
    }

    /** The broker announces service instances asynchronously; wait for the first one. */
    static void awaitService(RingloomRuntime runtime, String service, Duration timeout) throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (runtime.lowLevelClient(service).targetServices().isEmpty()) {
            if (System.nanoTime() > deadline) {
                throw new IllegalStateException("No instance of '" + service + "' registered within " + timeout);
            }
            Thread.sleep(10);
        }
    }
}
