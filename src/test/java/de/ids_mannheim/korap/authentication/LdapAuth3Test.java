package de.ids_mannheim.korap.authentication;

import com.unboundid.ldap.listener.InMemoryDirectoryServer;
import com.unboundid.ldap.listener.InMemoryDirectoryServerConfig;
import com.unboundid.ldap.listener.InMemoryListenerConfig;
import com.unboundid.ldap.sdk.LDAPException;
import com.unboundid.util.Base64;
import com.unboundid.util.StaticUtils;
import com.unboundid.util.ssl.KeyStoreKeyManager;
import com.unboundid.util.ssl.SSLUtil;
import com.unboundid.util.ssl.TrustAllTrustManager;
import com.unboundid.util.ssl.TrustStoreTrustManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.security.GeneralSecurityException;

import static de.ids_mannheim.korap.authentication.LdapAuth3.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class LdapAuth3Test {

    public static final String TEST_LDAP_CONF = "src/test/resources/test-ldap.conf";

    public static final String TEST_LDAP_BIND_CONF = "src/test/resources/test-ldap-bind.conf";

    private static final String SPECIAL_CHARS_PASSWORD = "ä(b)c\\d*";

    public static final String TEST_LDAPS_CONF = "src/test/resources/test-ldaps.conf";

    public static final String TEST_LDAP_TIMEOUT_CONF = "src/test/resources/test-ldap-timeout.conf";

    public static final String TEST_LDAPS_TS_CONF = "src/test/resources/test-ldaps-with-truststore.conf";

    public static final String TEST_LDAP_FALLBACK_CONF = "src/test/resources/test-ldap-fallback.conf";
    public static final String TEST_LDAP_FALLBACK_FAIL_CONF = "src/test/resources/test-ldap-fallback-fail.conf";
    public static final String TEST_LDAP_FALLBACK_PORT_CONF = "src/test/resources/test-ldap-fallback-port.conf";

    public static final String TEST_LDAP_USERS_LDIF = "src/test/resources/test-ldap-users.ldif";

    private static final String keyStorePath = "src/test/resources/keystore.p12";

    static InMemoryDirectoryServer server;

    @BeforeAll
    static void startDirectoryServer ()
            throws LDAPException, GeneralSecurityException {
        InMemoryDirectoryServerConfig config = new InMemoryDirectoryServerConfig(
                "dc=example,dc=com");
        config.addAdditionalBindCredentials("cn=admin,dc=example,dc=com",
                "adminpassword");
        config.setSchema(null);
        final SSLUtil serverSSLUtil = new SSLUtil(
                new KeyStoreKeyManager(keyStorePath, "password".toCharArray(),
                        "PKCS12", "server-cert"),
                new TrustStoreTrustManager(keyStorePath));
        final SSLUtil clientSslUtil = new SSLUtil(new TrustAllTrustManager());
        config.setListenerConfigs(// Listener name
                InMemoryListenerConfig.createLDAPConfig(// Listener name
                        "LDAP", // Listen address. (null = listen on all interfaces)
                        null, // Listen port (0 = automatically choose an available port)
                        3268, // StartTLS factory
                        clientSslUtil.createSSLSocketFactory()), // Listener name
                InMemoryListenerConfig.createLDAPSConfig(// Listener name
                        "LDAPS", // Listen address. (null = listen on all interfaces)
                        null, // Listen port (0 = automatically choose an available port)
                        3269, serverSSLUtil.createSSLServerSocketFactory(),
                        clientSslUtil.createSSLSocketFactory()));
        server = new InMemoryDirectoryServer(config);
        String configPath = TEST_LDAP_USERS_LDIF;
        server.importFromLDIF(true, configPath);
        server.startListening();
    }

    @AfterAll
    static void shutDownDirectoryServer () {
        server.shutDown(true);
    }

    @Test
    public void loginWithTimeout() throws LDAPException {
        // To trigger a timeout inside login(), we load TEST_LDAP_TIMEOUT_CONF which:
        // - sets a timeout for LDAP operations to the lowest value possible = 1ms;
        // - sets the host to be on the network, not localhost, to obtain a response
        // time > 1ms.
        // Depending on network behavior, the connection may fail immediately
        // (connection refused) or actually time out. Both outcomes indicate an
        // unreachable LDAP server under the configured constraints and are acceptable
        // here.
        int rc = LdapAuth3.login("testuser123", "password", TEST_LDAP_TIMEOUT_CONF);
        assertTrue(rc == LDAP_AUTH_RTIMEOUT || rc == LDAP_AUTH_RCONNECT,
                "Expected timeout or connection error, but got code=" + rc);
    }

    @Test
    public void loginWithExtraProfileNameWorks () throws LDAPException {
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("testuser123", "password", TEST_LDAP_CONF));
    }

    @Test
    public void loginWithUidWorks () throws LDAPException {
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("testuser", "password", TEST_LDAP_CONF));
    }

    @Test
    public void loginWithUidAndBase64PasswordWorks () throws LDAPException {
        final byte[] passwordBytes = StaticUtils.getBytes("password");
        String pw = Base64.encode(passwordBytes);
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("testuser", pw, TEST_LDAP_CONF));
    }

    @Test
    public void loginWithEmailWorks () throws LDAPException {
        final byte[] passwordBytes = StaticUtils.getBytes("password");
        String pw = Base64.encode(passwordBytes);
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("testuser@example.com", pw, TEST_LDAP_CONF));
    }

    @Test
    public void allLoginPasswordCombinationsWork () throws LDAPException {
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("uid", "userPassword", TEST_LDAP_CONF));
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("uid", "extraPassword", TEST_LDAP_CONF));
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("mail@example.org",
                "userPassword", TEST_LDAP_CONF));
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("mail@example.org",
                "extraPassword", TEST_LDAP_CONF));
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("extraProfile",
                "userPassword", TEST_LDAP_CONF));
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("extraProfile",
                "extraPassword", TEST_LDAP_CONF));
    }

    @Test
    public void loginWithWrongEmailFails () throws LDAPException {
        assertEquals(LDAP_AUTH_RUNKNOWN, LdapAuth3
                .login("notestuser@example.com", "topsecret", TEST_LDAP_CONF));
    }

    @Test
    public void loginWithEmailAndWrongPasswordFails () throws LDAPException {
        assertEquals(LDAP_AUTH_RUNKNOWN, LdapAuth3.login("testuser@example.com",
                "wrongpw", TEST_LDAP_CONF));
    }

    @Test
    public void loginWithUsernameAndWrongPasswordFails () throws LDAPException {
        assertEquals(LDAP_AUTH_RUNKNOWN,
                LdapAuth3.login("testuser", "wrongpw", TEST_LDAP_CONF));
    }

    @Test
    public void loginOfNotRegisteredUserFails () throws LDAPException {
        assertEquals(LDAP_AUTH_RNOTREG, LdapAuth3.login("not_registered_user",
                "topsecret", TEST_LDAP_CONF));
    }

    @Test
    public void blockedUserIsRefused () throws LDAPException {
        assertEquals(LDAP_AUTH_RLOCKED, LdapAuth3.login("nameOfBlockedUser",
                "topsecret", TEST_LDAP_CONF));
    }

    @Test
    public void loginWithUsernameOverSSLWorks () throws LDAPException {
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("testuser", "password", TEST_LDAPS_CONF));
    }

    @Test
    public void loginOnTrustedServerWorks () throws LDAPException {
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("testuser", "password", TEST_LDAPS_TS_CONF));
    }

    @Test
    public void loginOnTrustedServerWithWrongPassswordFails ()
            throws LDAPException {
        assertEquals(LDAP_AUTH_RUNKNOWN,
                LdapAuth3.login("testuser", "topsecrets", TEST_LDAPS_TS_CONF));
    }

    @Test
    public void passwordWithAsteriskWorks () throws LDAPException {
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("test", "top*ecret", TEST_LDAPS_CONF));
    }

    @Test
    public void passwordWithGlobOperatorFails () throws LDAPException {
        assertEquals(LDAP_AUTH_RUNKNOWN,
                LdapAuth3.login("testuser", "passw*", TEST_LDAPS_TS_CONF));
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("testuser", "password", TEST_LDAPS_TS_CONF));
    }

    @Test
    public void passwordWithSpecialCharsWorks () throws LDAPException {
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("specialchars",
                SPECIAL_CHARS_PASSWORD, TEST_LDAP_CONF));
        assertEquals(LDAP_AUTH_RUNKNOWN,
                LdapAuth3.login("specialchars", "*", TEST_LDAP_CONF));
    }

    // binding with the found DN (no ${password} in searchFilter)

    @Test
    public void bindWithAsteriskInPasswordWorks () throws LDAPException {
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("test", "top*ecret", TEST_LDAP_BIND_CONF));
    }

    @Test
    public void bindWithSpecialCharsInPasswordWorks () throws LDAPException {
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("specialchars",
                SPECIAL_CHARS_PASSWORD, TEST_LDAP_BIND_CONF));
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("specialchars@example.org",
                SPECIAL_CHARS_PASSWORD, TEST_LDAP_BIND_CONF));
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("specialcharsProfile",
                SPECIAL_CHARS_PASSWORD, TEST_LDAP_BIND_CONF));
    }

    @Test
    public void bindWithWrongPasswordFails () throws LDAPException {
        assertEquals(LDAP_AUTH_RUNKNOWN,
                LdapAuth3.login("test", "top*", TEST_LDAP_BIND_CONF));
        assertEquals(LDAP_AUTH_RUNKNOWN,
                LdapAuth3.login("test", "*", TEST_LDAP_BIND_CONF));
        assertEquals(LDAP_AUTH_RUNKNOWN, LdapAuth3.login("specialchars",
                "\\c3\\a4\\28b\\29c\\5cd\\2a", TEST_LDAP_BIND_CONF));
    }

    @Test
    public void bindWithEmptyPasswordFails () throws LDAPException {
        assertEquals(LDAP_AUTH_RUNKNOWN,
                LdapAuth3.login("test", "", TEST_LDAP_BIND_CONF));
    }

    @Test
    public void bindTriesAllMatchingEntries () throws LDAPException {
        // "dupuser" is the uid of one entry and the extraProfile of another,
        // both have the same mail
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("dupuser", "staffPassword",
                TEST_LDAP_BIND_CONF));
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("dupuser",
                "externalPassword", TEST_LDAP_BIND_CONF));
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("dupuser@example.org",
                "staffPassword", TEST_LDAP_BIND_CONF));
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("dupuser@example.org",
                "externalPassword", TEST_LDAP_BIND_CONF));
        assertEquals(LDAP_AUTH_RUNKNOWN, LdapAuth3.login("dupuser",
                "wrongPassword", TEST_LDAP_BIND_CONF));
    }

    @Test
    public void bindAppliesExtraFiltersToBoundEntry () throws LDAPException {
        // the password matches an unregistered and a registered entry
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("dupnotreg",
                "samePassword", TEST_LDAP_BIND_CONF));
        // the password only matches the blocked entry, the other one is not
        // blocked but must not make the login succeed
        assertEquals(LDAP_AUTH_RLOCKED, LdapAuth3.login("dupblocked",
                "blockedPassword", TEST_LDAP_BIND_CONF));
        assertEquals(LDAP_AUTH_ROK, LdapAuth3.login("dupblocked",
                "otherPassword", TEST_LDAP_BIND_CONF));
    }

    @Test
    public void extraFiltersMustMatchTheSameEntry () throws LDAPException {
        // one entry is registered, the other one is not blocked, but neither
        // is both; with the password in the search filter as well as binding
        for (String conf : new String[] { TEST_LDAP_CONF,
                TEST_LDAP_BIND_CONF }) {
            assertNotEquals(LDAP_AUTH_ROK,
                    LdapAuth3.login("dupmixed", "mixedPassword", conf), conf);
        }
    }

    @Test
    public void bindAppliesExtraFilters () throws LDAPException {
        assertEquals(LDAP_AUTH_RLOCKED, LdapAuth3.login("nameOfBlockedUser",
                "cGFzc3dvcmQ=", TEST_LDAP_BIND_CONF));
        assertEquals(LDAP_AUTH_RNOTREG, LdapAuth3.login("not_registered_user",
                "cGFzc3dvcmQ=", TEST_LDAP_BIND_CONF));
    }

    @Test
    public void passwordWithExistenceOperatorFails () throws LDAPException {
        assertEquals(LDAP_AUTH_RUNKNOWN,
                LdapAuth3.login("testuser", "*", TEST_LDAPS_TS_CONF));
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("testuser", "password", TEST_LDAPS_TS_CONF));
    }

    @Test
    public void gettingMailAttributeForUid () throws LDAPException {
        assertEquals("testuser@example.com",
            LdapAuth3.getEmail("testuser", TEST_LDAP_CONF));
        assertEquals("peter@example.org",
            LdapAuth3.getEmail("testuser2", TEST_LDAPS_CONF));
        assertEquals(null, LdapAuth3.getEmail("non-exsting", TEST_LDAPS_CONF));
    }

    @Test
    public void gettingUsernameForEmail () throws LDAPException {
        assertEquals("idsTestUser",
            LdapAuth3.getUsername("testuser@example.com", TEST_LDAP_CONF));
        assertEquals("testuser2",
            LdapAuth3.getUsername("peter@example.org", TEST_LDAPS_CONF));
        assertEquals(null,
                LdapAuth3.getUsername("non-exsting", TEST_LDAPS_CONF));
        assertEquals("testuser2",
            LdapAuth3.getUsername("testUser2", TEST_LDAPS_CONF));
        // login with uid, get idsC2Profile username
        assertEquals("idsTestUser",
            LdapAuth3.getUsername("testUser", TEST_LDAPS_CONF));
    }

    @Test
    public void gettingMailAttributeForNotRegisteredUserWorks ()
            throws LDAPException {
        assertEquals("not_registered_user@example.com",
            LdapAuth3.getEmail("not_registered_user", TEST_LDAP_CONF));
    }

    @Test
    public void gettingMailAttributeForBlockedUserWorks ()
            throws LDAPException {
        assertEquals("nameOfBlockedUser@example.com",
            LdapAuth3.getEmail("nameOfBlockedUser", TEST_LDAP_CONF));
    }

    @Test
    public void canLoadLdapConfig () {
        LDAPConfig ldapConfig = new LDAPConfig(TEST_LDAPS_CONF);
        assertEquals(3269, ldapConfig.port);
        assertEquals("localhost", ldapConfig.host);
    }

    @Test
    public void loginWithFallbackWorks () throws LDAPException {
        // `test-ldap-fallback.conf` defines `host = invalid.local, localhost`
        // Should connect to localhost successfully after failing on invalid.local
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("testuser", "password", TEST_LDAP_FALLBACK_CONF));
    }

    @Test
    public void loginWithFallbackFails () throws LDAPException {
        // `test-ldap-fallback-fail.conf` defines `host = invalid1.local, invalid2.local`
        // Should return LDAP_AUTH_RCONNECT or LDAP_AUTH_RTIMEOUT depending on network
        int rc = LdapAuth3.login("testuser", "password", TEST_LDAP_FALLBACK_FAIL_CONF);
        assertTrue(rc == LDAP_AUTH_RCONNECT || rc == LDAP_AUTH_RTIMEOUT,
                "Expected connection failure, but got code=" + rc);
    }

    @Test
    public void loginWithFallbackAndPortWorks () throws LDAPException {
        // `test-ldap-fallback-port.conf` defines `host = invalid.local, localhost:3268`
        // and a default port of 1111 which is wrong
        // Should connect to localhost on port 3268 specifically
        assertEquals(LDAP_AUTH_ROK,
                LdapAuth3.login("testuser", "password", TEST_LDAP_FALLBACK_PORT_CONF));
    }
}
