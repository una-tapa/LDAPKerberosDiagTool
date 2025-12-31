# LDAP Kerberos Diagnostic Tool

A comprehensive diagnostic tool to troubleshoot LDAP authentication issues with Kerberos, specifically targeting **Error Code 49 (data 52e)** - Invalid Credentials.

## Java Version Requirements

**Recommended: Java 8 (1.8) or higher**

The code uses standard Java APIs that are compatible with:
- ✅ **Java 8 (1.8)** - Recommended minimum version
- ✅ **Java 11** - Fully compatible
- ✅ **Java 17** - Fully compatible
- ✅ **Java 21** - Fully compatible

### Why Java 8+?

The tool uses:
- `javax.naming.*` - JNDI/LDAP APIs (available since Java 1.3)
- `javax.security.auth.*` - JAAS APIs (available since Java 1.4)
- `String.repeat()` - **Requires Java 11+** (used for formatting)

**Note:** If you need to use Java 8, replace `"=".repeat(80)` with a custom repeat method or use the Java 8 compatible version.

## Quick Start

### 1. Compilation

```bash
# For Java 8
javac -source 8 -target 8 LdapKerberosDiagnosticToolJava8.java

# For Java 11+
javac LdapKerberosDiagnosticTool.java

# Check your Java version
java -version
```

### 2. Configuration

Update these files with your environment details:

**jaas.conf** - Update:
- `keyTab` path
- `principal` (must match AD UserPrincipalName exactly)

**krb5.conf** - Update:
- `default_realm`
- `kdc` hostnames
- `domain_realm` mappings

**LdapKerberosDiagnosticTool.java** - Update constants:
- `LDAP_URL`
- `SEARCH_BASE`
- `JAAS_CONFIG_FILE` path
- `KRB5_CONFIG_FILE` path

### 3. Execution

```bash
# Run with output to console
java LdapKerberosDiagnosticTool

# Run with output to file (recommended - output is very verbose)
java LdapKerberosDiagnosticTool > diagnostic_output.txt 2>&1

# Run Java 8 version
java LdapKerberosDiagnosticToolJava8 > diagnostic_output.txt 2>&1

# Run with specific Java version (if multiple installed)
/path/to/java8/bin/java LdapKerberosDiagnosticTool
```

## What This Tool Does

1. **Enables comprehensive debugging** - Shows all Kerberos and LDAP communication
2. **Displays configuration** - Shows what files are being used
3. **Authenticates with Kerberos** - Gets a ticket from the KDC
4. **Shows ticket details** - Displays the principal names being used
5. **Attempts LDAP connection** - Tests the actual LDAP bind
6. **Analyzes errors** - Provides detailed explanations for failures

## Understanding the Output

The tool produces verbose output showing:

### Kerberos Debug Output
```
>>> KrbAsReq creating message
>>> KDCCommunication: kdc=dc1.realm.com UDP:88
>>> KrbAsRep cons in KrbAsReq.getReply serviceaccount@REALM.COM
```
This shows what principal is sent to the KDC and what ticket is received.

### Ticket Information
```
Client Principal: serviceaccount@REALM.COM
Server Principal: krbtgt/REALM.COM@REALM.COM
```
This shows the actual Kerberos ticket obtained.

### LDAP BER Traces
```
ldap://dc1.realm.com:636/dc=domain,dc=com
SASL bind: mechanism=GSSAPI
```
This shows the LDAP protocol messages.

## Common Issues

### Error Code 49 - data 52e (Invalid Credentials)

**Root Cause:** Principal name mismatch between keytab and Active Directory

**Check:**
1. Principal in `jaas.conf`
2. Principal in keytab file (`ktab -l -e -t your.keytab`)
3. UserPrincipalName in AD (`Get-ADUser username | Select UserPrincipalName`)
4. Principal in Kerberos ticket (from tool output)

**All four must match exactly!**

### Compilation Errors

If you get compilation errors with `String.repeat()`:

**Option 1:** Use Java 11+
```bash
javac LdapKerberosDiagnosticTool.java
```

**Option 2:** Use the Java 8 compatible version
```bash
javac -source 8 -target 8 LdapKerberosDiagnosticToolJava8.java
```

## Files in This Project

- **LdapKerberosDiagnosticTool.java** - Main diagnostic tool (Java 11+)
- **LdapKerberosDiagnosticToolJava8.java** - Java 8 compatible version
- **LDAP_KERBEROS_DIAGNOSTIC_GUIDE.md** - Comprehensive troubleshooting guide
- **sample_jaas.conf** - JAAS configuration template
- **sample_krb5.conf** - Kerberos configuration template
- **README.md** - This file

## Troubleshooting Commands

```bash
# Verify keytab contents
ktab -l -e -t your.keytab

# Test keytab with kinit
kinit -kt your.keytab principal@REALM.COM

# Check obtained ticket
klist

# Verify SPN in Active Directory
setspn -L serviceaccount

# Check UserPrincipalName in AD
Get-ADUser serviceaccount | Select UserPrincipalName
```

## Support

For detailed troubleshooting steps, see [**LDAP_KERBEROS_DIAGNOSTIC_GUIDE.md**](https://github.com/una-tapa/LDAPKerberosDiagTool/blob/main/LDAP_KERBEROS_DIAGNOSTIC_GUIDE.md).

## About
This LDAP Kerberos diagnostic tool was developed for the WebSphere Application Server Security (WASSEC) team to assist with troubleshooting Kerberos authentication issues in enterprise environments and developped with Bob (AI Assistant) 

## License
This is a diagnostic tool for troubleshooting purposes. 


