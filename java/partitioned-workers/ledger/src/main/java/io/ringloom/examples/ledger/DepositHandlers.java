// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.ledger;

import io.ringloom.examples.ledger.sbe.DepositDecoder;
import io.ringloom.framework.annotation.RingloomHandler;
import io.ringloom.framework.annotation.RingloomPartitionKey;
import io.ringloom.framework.annotation.RingloomServiceComponent;
import io.ringloom.framework.dispatch.MessageContext;
import io.ringloom.service.RingloomStatus;
import java.util.concurrent.ConcurrentHashMap;

// tag::handler[]
@RingloomServiceComponent
public final class DepositHandlers {
    /** One deposit stream per account. Only the worker that owns an account touches its state. */
    private static final class Account {
        long balanceCents;
        long lastSequence;
        boolean inOrder = true;
        Thread worker;
        boolean oneWorker = true;
    }

    private final ConcurrentHashMap<Long, Account> accounts = new ConcurrentHashMap<>();

    /**
     * accountId is the partition key: every deposit for an account goes to the same worker, in the
     * order the sender sent it. Different accounts run on different workers in parallel.
     */
    @RingloomHandler(templateId = DepositDecoder.TEMPLATE_ID)
    public int onDeposit(@RingloomPartitionKey("accountId") DepositDecoder deposit, MessageContext context) {
        // The decoder reads the worker's copy of the payload; it is valid only during this call.
        Account account = accounts.computeIfAbsent(deposit.accountId(), id -> new Account());
        long sequence = deposit.sequence();
        if (sequence != account.lastSequence + 1) {
            account.inOrder = false;
        }
        account.lastSequence = sequence;
        if (account.worker == null) {
            account.worker = Thread.currentThread();
        } else if (account.worker != Thread.currentThread()) {
            account.oneWorker = false;
        }
        account.balanceCents += deposit.amountCents();
        if (sequence % 25 == 0) {
            System.out.printf("ledger: account %d deposits=%d balance=%d in-order=%b one-worker=%b on %s%n",
                    deposit.accountId(), sequence, account.balanceCents, account.inOrder, account.oneWorker,
                    account.worker.getName());
        }
        return RingloomStatus.OK;
    }
}
// end::handler[]
