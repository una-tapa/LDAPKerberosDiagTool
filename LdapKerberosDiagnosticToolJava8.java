import javax.naming.*;
import javax.naming.directory.*;
import javax.naming.ldap.*;
import javax.security.auth.Subject;
import javax.security.auth.callback.*;
import javax.security.auth.login.*;
import javax.security.auth.kerberos.*;
import java.io.*;
import java.util.*;
import java.security.PrivilegedAction;
import java.security.Principal;

/**
 * Enhanced LDAP Kerberos Diagnostic Tool - Java 8 Compatible Version
 * 
 * This tool helps diagnose LDAP authentication issues with Kerberos by:
 * 1. Capturing detailed Kerberos ticket information
 * 2. Logging what credentials are sent to the KDC
 * 3. Showing the actual principal names being used
 * 4. Providing detailed error analysis for Error Code 49 (data 52e)
 * 
 * Error Code 49 with data 52e means: "Invalid credentials" - typically:
 * - Wrong password in keytab
 * - Principal name mismatch between keytab and AD
 * - SPN not registered correctly in Active Directory
 * - UserPrincipalName doesn't match Kerberos Principal Name
 * 
 * JAVA 8 COMPATIBILITY:
 * This version replaces String.repeat() with a custom method for Java 8 compatibility.
 */
public class LdapKerberosDiagnosticToolJava8 {
    
    // Configuration - UPDATE THESE VALUES
    private static final String LDAP_URL = "ldaps://your-dc.domain.com:636";
    private static final String SEARCH_BASE = "dc=domain,dc=com";
    private static final String SEARCH_FILTER = "(objectClass=user)";
    private static final String JAAS_CONFIG_FILE = "jaas.conf";
    private static final String KRB5_CONFIG_FILE = "krb5.conf";
    
    /**
     * Java 8 compatible string repeat method
     */
    private static String repeat(String str, int count) {
        StringBuilder sb = new StringBuilder(str.length() * count);
        for (int i = 0; i < count; i++) {
            sb.append(str);
        }
        return sb.toString();
    }
    
    public static void main(String[] args) {
        System.out.println(repeat("=", 80));
        System.out.println("LDAP KERBEROS DIAGNOSTIC TOOL (Java 8 Compatible)");
        System.out.println(repeat("=", 80));
        
        // Enable ALL Kerberos and LDAP debugging
        enableDetailedDebugging();
        
        try {
            // Step 1: Display configuration
            displayConfiguration();
            
            // Step 2: Verify Kerberos configuration
            verifyKerberosConfig();
            
            // Step 3: Attempt to get Kerberos ticket
            Subject subject = authenticateWithKerberos();
            
            // Step 4: Display ticket information
            displayTicketInformation(subject);
            
            // Step 5: Attempt LDAP connection
            performLdapConnection(subject);
            
        } catch (Exception e) {
            System.err.println("\n" + repeat("=", 80));
            System.err.println("ERROR OCCURRED");
            System.err.println(repeat("=", 80));
            analyzeError(e);
        }
    }
    
    private static void enableDetailedDebugging() {
        System.out.println("\n[1] Enabling detailed debugging...");
        
        // Kerberos debugging - THIS SHOWS WHAT'S SENT TO KDC
        System.setProperty("sun.security.krb5.debug", "true");
        System.setProperty("sun.security.jgss.debug", "true");
        
        // LDAP debugging - THIS SHOWS LDAP PROTOCOL DETAILS
        System.setProperty("com.sun.jndi.ldap.trace.ber", "true");
        System.setProperty("com.sun.jndi.ldap.connect.pool.debug", "true");
        
        // JAAS debugging
        System.setProperty("java.security.debug", "gssloginconfig,configfile,configparser,logincontext");
        
        System.out.println("✓ Debug flags enabled");
        System.out.println("  - Kerberos: sun.security.krb5.debug=true (shows KDC communication)");
        System.out.println("  - GSS: sun.security.jgss.debug=true (shows GSS-API details)");
        System.out.println("  - LDAP BER: com.sun.jndi.ldap.trace.ber=true (shows LDAP packets)");
        System.out.println("  - JAAS: java.security.debug enabled");
    }
    
    private static void displayConfiguration() {
        System.out.println("\n[2] Current Configuration:");
        System.out.println(repeat("-", 80));
        System.out.println("LDAP URL: " + LDAP_URL);
        System.out.println("Search Base: " + SEARCH_BASE);
        System.out.println("JAAS Config: " + JAAS_CONFIG_FILE);
        System.out.println("Krb5 Config: " + KRB5_CONFIG_FILE);
        System.out.println("Java Version: " + System.getProperty("java.version"));
        System.out.println("OS: " + System.getProperty("os.name"));
        
        // Check if config files exist
        File jaasFile = new File(JAAS_CONFIG_FILE);
        File krb5File = new File(KRB5_CONFIG_FILE);
        
        System.out.println("\nConfiguration Files:");
        System.out.println("  JAAS Config exists: " + jaasFile.exists() + 
                         (jaasFile.exists() ? " (" + jaasFile.getAbsolutePath() + ")" : ""));
        System.out.println("  Krb5 Config exists: " + krb5File.exists() + 
                         (krb5File.exists() ? " (" + krb5File.getAbsolutePath() + ")" : ""));
        
        // Display JAAS config content
        if (jaasFile.exists()) {
            System.out.println("\nJAAS Configuration Content:");
            BufferedReader br = null;
            try {
                br = new BufferedReader(new FileReader(jaasFile));
                String line;
                while ((line = br.readLine()) != null) {
                    System.out.println("  " + line);
                }
            } catch (IOException e) {
                System.err.println("  Error reading JAAS config: " + e.getMessage());
            } finally {
                if (br != null) {
                    try {
                        br.close();
                    } catch (IOException e) {
                        // Ignore close exception
                    }
                }
            }
        }
        
        // Display Krb5 config content
        if (krb5File.exists()) {
            System.out.println("\nKerberos Configuration Content:");
            BufferedReader br = null;
            try {
                br = new BufferedReader(new FileReader(krb5File));
                String line;
                while ((line = br.readLine()) != null) {
                    System.out.println("  " + line);
                }
            } catch (IOException e) {
                System.err.println("  Error reading Krb5 config: " + e.getMessage());
            } finally {
                if (br != null) {
                    try {
                        br.close();
                    } catch (IOException e) {
                        // Ignore close exception
                    }
                }
            }
        }
    }
    
    private static void verifyKerberosConfig() {
        System.out.println("\n[3] Verifying Kerberos Configuration:");
        System.out.println(repeat("-", 80));
        
        System.setProperty("java.security.krb5.conf", KRB5_CONFIG_FILE);
        System.setProperty("java.security.auth.login.config", JAAS_CONFIG_FILE);
        
        System.out.println("✓ System properties set");
        System.out.println("  - java.security.krb5.conf=" + System.getProperty("java.security.krb5.conf"));
        System.out.println("  - java.security.auth.login.config=" + System.getProperty("java.security.auth.login.config"));
    }
    
    private static Subject authenticateWithKerberos() throws LoginException {
        System.out.println("\n[4] Authenticating with Kerberos:");
        System.out.println(repeat("-", 80));
        System.out.println(">>> WATCH THE OUTPUT BELOW - IT SHOWS WHAT'S SENT TO KDC <<<\n");
        
        LoginContext lc = new LoginContext("LdapKerberosClient");
        lc.login();
        
        Subject subject = lc.getSubject();
        System.out.println("\n✓ Kerberos authentication successful");
        
        return subject;
    }
    
    private static void displayTicketInformation(Subject subject) {
        System.out.println("\n[5] Kerberos Ticket Information:");
        System.out.println(repeat("-", 80));
        System.out.println(">>> THIS SHOWS WHAT PRINCIPAL IS BEING USED <<<\n");
        
        // Display all principals
        Set<Principal> principals = subject.getPrincipals();
        System.out.println("Principals in Subject:");
        for (Principal principal : principals) {
            System.out.println("  - " + principal.getClass().getName() + ": " + principal.getName());
            
            if (principal instanceof KerberosPrincipal) {
                KerberosPrincipal kp = (KerberosPrincipal) principal;
                System.out.println("    Realm: " + kp.getRealm());
                System.out.println("    Name Type: " + kp.getNameType());
            }
        }
        
        // Display Kerberos tickets
        Set<KerberosTicket> tickets = subject.getPrivateCredentials(KerberosTicket.class);
        System.out.println("\nKerberos Tickets:");
        for (KerberosTicket ticket : tickets) {
            System.out.println("  Client Principal: " + ticket.getClient());
            System.out.println("  Server Principal: " + ticket.getServer());
            System.out.println("  Start Time: " + ticket.getStartTime());
            System.out.println("  End Time: " + ticket.getEndTime());
            System.out.println("  Is Forwardable: " + ticket.isForwardable());
            System.out.println("  Is Renewable: " + ticket.isRenewable());
            System.out.println("  ---");
        }
        
        // Display KerberosKey information
        Set<KerberosKey> keys = subject.getPrivateCredentials(KerberosKey.class);
        System.out.println("\nKerberos Keys:");
        for (KerberosKey key : keys) {
            System.out.println("  Principal: " + key.getPrincipal());
            System.out.println("  Key Version: " + key.getVersionNumber());
            System.out.println("  Algorithm: " + key.getAlgorithm());
            System.out.println("  ---");
        }
        
        if (principals.isEmpty() && tickets.isEmpty() && keys.isEmpty()) {
            System.err.println("⚠ WARNING: No Kerberos credentials found in Subject!");
        }
    }
    
    private static void performLdapConnection(Subject subject) {
        System.out.println("\n[6] Attempting LDAP Connection:");
        System.out.println(repeat("-", 80));
        System.out.println(">>> WATCH FOR LDAP BER TRACES AND GSS-API CALLS <<<\n");
        
        Subject.doAs(subject, new PrivilegedAction<Void>() {
            public Void run() {
                try {
                    // Setup LDAP environment
                    Hashtable<String, String> env = new Hashtable<String, String>();
                    env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
                    env.put(Context.PROVIDER_URL, LDAP_URL);
                    env.put(Context.SECURITY_AUTHENTICATION, "GSSAPI");
                    env.put(Context.SECURITY_PROTOCOL, "ssl");
                    env.put("java.naming.ldap.factory.socket", "javax.net.ssl.SSLSocketFactory");
                    
                    System.out.println("LDAP Environment Properties:");
                    for (Map.Entry<String, String> entry : env.entrySet()) {
                        System.out.println("  " + entry.getKey() + " = " + entry.getValue());
                    }
                    System.out.println();
                    
                    // Connect to LDAP
                    System.out.println("Connecting to LDAP server...");
                    LdapContext ctx = new InitialLdapContext(env, null);
                    System.out.println("✓ Connected successfully!\n");
                    
                    // Perform a simple search
                    System.out.println("Performing search: " + SEARCH_FILTER);
                    SearchControls controls = new SearchControls();
                    controls.setSearchScope(SearchControls.SUBTREE_SCOPE);
                    controls.setCountLimit(5); // Limit results
                    
                    NamingEnumeration<SearchResult> results = ctx.search(SEARCH_BASE, SEARCH_FILTER, controls);
                    
                    int count = 0;
                    while (results.hasMore()) {
                        SearchResult result = results.next();
                        System.out.println("  Found: " + result.getNameInNamespace());
                        count++;
                    }
                    System.out.println("✓ Search completed. Found " + count + " results.");
                    
                    ctx.close();
                    
                } catch (NamingException e) {
                    System.err.println("✗ LDAP Error: " + e.getMessage());
                    analyzeError(e);
                }
                return null;
            }
        });
    }
    
    private static void analyzeError(Exception e) {
        System.err.println("\nError Type: " + e.getClass().getName());
        System.err.println("Error Message: " + e.getMessage());
        
        if (e instanceof javax.naming.AuthenticationException) {
            String message = e.getMessage();
            
            System.err.println("\n" + repeat("=", 80));
            System.err.println("AUTHENTICATION ERROR ANALYSIS");
            System.err.println(repeat("=", 80));
            
            if (message != null && message.contains("data 52e")) {
                System.err.println("\n⚠ ERROR CODE 49 - data 52e: INVALID CREDENTIALS");
                System.err.println("\nThis error means the credentials are invalid. Common causes:");
                System.err.println("\n1. KEYTAB ISSUES:");
                System.err.println("   - Wrong password in keytab file");
                System.err.println("   - Keytab was created for a different principal");
                System.err.println("   - Keytab is outdated (password changed in AD)");
                System.err.println("\n2. PRINCIPAL NAME MISMATCH:");
                System.err.println("   - Principal in keytab doesn't match what's in Active Directory");
                System.err.println("   - Check: ktab -l -e -t <keytab-file> to see what's in keytab");
                System.err.println("   - The principal name MUST exactly match the UserPrincipalName in AD");
                System.err.println("\n3. SPN (Service Principal Name) ISSUES:");
                System.err.println("   - SPN not registered in Active Directory");
                System.err.println("   - SPN registered to wrong account");
                System.err.println("   - Check AD with: setspn -L <account-name>");
                System.err.println("\n4. WHAT TO CHECK IN YOUR JAAS CONFIG:");
                System.err.println("   - principal = \"user@REALM\" must match AD UserPrincipalName");
                System.err.println("   - useKeyTab = true");
                System.err.println("   - keyTab = \"/path/to/file.keytab\"");
                System.err.println("   - storeKey = true");
                System.err.println("\n5. DEBUGGING STEPS:");
                System.err.println("   a) Verify keytab contents:");
                System.err.println("      ktab -l -e -t your.keytab");
                System.err.println("   b) Test keytab with kinit:");
                System.err.println("      kinit -kt your.keytab principal@REALM");
                System.err.println("   c) Check if ticket was obtained:");
                System.err.println("      klist");
                System.err.println("   d) Verify SPN in AD:");
                System.err.println("      setspn -L account-name");
                System.err.println("   e) Check UserPrincipalName in AD:");
                System.err.println("      Get-ADUser username | Select UserPrincipalName");
                
            } else if (message != null && message.contains("data 6")) {
                System.err.println("\n⚠ ERROR CODE 49 - data 6: PRINCIPAL UNKNOWN");
                System.err.println("\nThis error means the principal name is not found in Active Directory.");
                System.err.println("\nCommon causes:");
                System.err.println("1. UserPrincipalName in AD doesn't match what's in keytab");
                System.err.println("2. Principal name format is wrong (should be user@REALM)");
                System.err.println("3. Account doesn't exist in AD");
                System.err.println("4. Wrong realm/domain specified");
                
            } else {
                System.err.println("\nGeneral authentication failure. Check:");
                System.err.println("1. Network connectivity to KDC");
                System.err.println("2. Kerberos configuration (krb5.conf)");
                System.err.println("3. JAAS configuration");
                System.err.println("4. Keytab file permissions and location");
            }
            
            System.err.println("\n" + repeat("=", 80));
            System.err.println("WHAT THE DEBUG OUTPUT TELLS YOU:");
            System.err.println(repeat("=", 80));
            System.err.println("\nLook for these key sections in the debug output above:");
            System.err.println("\n1. 'KrbAsReq' messages - Shows AS-REQ sent to KDC");
            System.err.println("   - Contains the principal name being requested");
            System.err.println("   - Shows which KDC is being contacted");
            System.err.println("\n2. 'KrbAsRep' or 'KrbError' - Shows KDC response");
            System.err.println("   - If KrbError, shows the exact Kerberos error code");
            System.err.println("\n3. 'Principal is' messages - Shows which principal is being used");
            System.err.println("\n4. 'LDAP BER' traces - Shows LDAP protocol messages");
            System.err.println("   - Look for SASL GSSAPI bind attempts");
            System.err.println("   - Shows what's sent to LDAP server");
        }
        
        System.err.println("\n" + repeat("=", 80));
        System.err.println("STACK TRACE:");
        System.err.println(repeat("=", 80));
        e.printStackTrace();
    }
}

// Made with Bob - Java 8 Compatible Version