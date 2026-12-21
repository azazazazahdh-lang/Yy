/*
 * OpenVPN for Android public remote API, sourced from remoteExample.
 * Copyright 2013-2014 Arne Schwabe; licensed under Apache License 2.0.
 * See vietnam-vpn/licenses/LICENSE.remoteExample.
 */
package de.blinkt.openvpn.api;

oneway interface IOpenVPNStatusCallback {
    void newStatus(String uuid, String state, String message, String level);
}
