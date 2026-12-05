// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.requests;

// tag::templates[]
/** Template ids identify message types on the wire; both sides must agree on them. */
public final class QuoteTemplates {
    public static final int QUOTE_REQUEST = 20;
    public static final int QUOTE = 21;

    private QuoteTemplates() {}
}
// end::templates[]
