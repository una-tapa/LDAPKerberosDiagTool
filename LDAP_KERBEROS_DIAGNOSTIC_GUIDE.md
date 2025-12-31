# LDAP Kerberos Diagnostic Tool - Complete Guide

## Overview

Your teammate is experiencing **LDAP Error Code 49 with data 52e**, which means "Invalid Credentials" during Kerberos authentication. This diagnostic tool will help identify exactly what's being sent to the KDC (Key Distribution Center) and why the authentication is failing.

## Understanding the Error

### Error Code 49 - data 52e: Invalid Credentials

```
8009030C: LdapErr: DSID-0C0906E6, comment: AcceptSecurityContext error, data 52e
```

This specific error means:
- The Kerberos ticket was obtained successfully from the KDC
- BUT the LDAP server (Active Directory) rejected the credentials
- Most common cause: **Principal name mismatch** between keytab and Active Directory

### Common Root Causes

1. **UserPrincipalName mismatch**: The UPN in AD doesn't match what's in the keytab
2. **Wrong password in keytab**: Keytab was created with wrong password or password changed in AD
3. **SPN not registered**: Service Principal Name not properly registered in Active Directory
4. **Keytab principal format**: Using wrong format (should be `user@REALM`, not `user@domain.com`)

## What This Tool Does

The diagnostic tool enables comprehensive debugging to show:

1. **What's sent to the KDC** - Via `sun.security.krb5.debug=true`
   - Shows the AS-REQ (Authentication Service Request)
   - Displays the principal name being requested
   - Shows which KDC is contacted

2. **Kerberos ticket details** - Shows the actual ticket obtained
   - Client principal name
   - Server principal name
   - Ticket validity period

3. **LDAP protocol messages** - Via `com.sun.jndi.ldap.trace.ber=true`
   - Shows SASL GSSAPI bind attempts
   - Displays what's sent to the LDAP server
   - Captures the exact error response

4. **GSS-API calls** - Via `sun.security.jgss.debug=true`
   - Shows security context establishment
   - Displays credential usage

## Setup Instructions

### 1. Create Required Configuration Files

#### jaas.conf
```
LdapKerberosClient {
    com.sun.security.auth.module.Krb5LoginModule required
    useKeyTab=true
    keyTab="/path/to/your.keytab"
    principal="serviceaccount@REALM.COM"
    storeKey=true
    debug=true;
};
```

**CRITICAL**: The `principal` value MUST exactly match:
- The UserPrincipalName in Active Directory
- The principal in the keytab file
- Format: `username@REALM` (REALM in UPPERCASE)

#### krb5.conf
```
[libdefaults]
    default_realm = REALM.COM
    dns_lookup_kdc = true
    dns_lookup_realm = false
    ticket_lifetime = 24h
    renew_lifetime = 7d
    forwardable = true
    default_tkt_enctypes = aes256-cts-hmac-sha1-96 aes128-cts-hmac-sha1-96 rc4-hmac
    default_tgs_enctypes = aes256-cts-hmac-sha1-96 aes128-cts-hmac-sha1-96 rc4-hmac
    permitted_enctypes = aes256-cts-hmac-sha1-96 aes128-cts-hmac-sha1-96 rc4-hmac

[realms]
    REALM.COM = {
        kdc = dc1.realm.com:88
        kdc = dc2.realm.com:88
        admin_server = dc1.realm.com:749
        default_domain = realm.com
    }

[domain_realm]
    .realm.com = REALM.COM
    realm.com = REALM.COM
```

### 2. Update the Tool Configuration

Edit `LdapKerberosDiagnosticTool.java` and update these constants:

```java
private static final String LDAP_URL = "ldaps://your-dc.domain.com:636";
private static final String SEARCH_BASE = "dc=domain,dc=com";
private static final String SEARCH_FILTER = "(objectClass=user)";
private static final String JAAS_CONFIG_FILE = "jaas.conf";
private static final String KRB5_CONFIG_FILE = "krb5.conf";
```

### 3. Compile and Run

```bash
# Compile
javac LdapKerberosDiagnosticTool.java

# Run (output will be VERY verbose - redirect to file)
java LdapKerberosDiagnosticTool > diagnostic_output.txt 2>&1
```

## Interpreting the Output

### Section 1: Configuration Display
Shows all configuration files and their contents. Verify:
- Files exist and are readable
- Paths are correct
- Principal names match

### Section 2: Kerberos Debug Output
**THIS IS THE KEY SECTION** - Look for:

```
>>> KrbAsReq creating message
>>> KrbKdcReq send: kdc=dc1.realm.com UDP:88, timeout=30000, number of retries=3
>>> KDCCommunication: kdc=dc1.realm.com UDP:88, timeout=30000
>>> KrbKdcReq send: #bytes read=1234
```

This shows:
- **What principal is being requested** (look for "cname=" lines)
- **Which KDC is contacted**
- **Whether the KDC responds successfully**

If you see `KrbError` instead of `KrbAsRep`, the KDC rejected the request.

### Section 3: Ticket Information
Shows the obtained Kerberos ticket:

```
Client Principal: serviceaccount@REALM.COM
Server Principal: krbtgt/REALM.COM@REALM.COM
```

**CRITICAL CHECK**: The Client Principal shown here MUST match:
1. The UserPrincipalName in Active Directory
2. The principal in your keytab file

### Section 4: LDAP Connection Attempt
Shows LDAP BER traces:

```
ldap://dc1.realm.com:636/dc=domain,dc=com
SASL bind: mechanism=GSSAPI
```

If Error 49 occurs here, it means:
- Kerberos ticket was obtained successfully
- BUT LDAP server rejected it
- Usually means principal name mismatch

## Troubleshooting Steps

### Step 1: Verify Keytab Contents

```bash
# List keytab entries
ktab -l -e -t your.keytab

# Or on Linux/Unix
klist -kte your.keytab
```

Expected output:
```
1 serviceaccount@REALM.COM (AES256)
2 serviceaccount@REALM.COM (AES128)
```

**The principal name here MUST match Active Directory UserPrincipalName exactly.**

### Step 2: Test Keytab with kinit

```bash
# Try to get a ticket using the keytab
kinit -kt your.keytab serviceaccount@REALM.COM

# Check if ticket was obtained
klist
```

If this fails, the keytab is invalid or password is wrong.

### Step 3: Verify Active Directory Configuration

In Active Directory, check:

```powershell
# Check UserPrincipalName
Get-ADUser serviceaccount | Select-Object UserPrincipalName, SamAccountName

# Check Service Principal Names
setspn -L serviceaccount
```

**CRITICAL**: The UserPrincipalName MUST match what's in your keytab.

### Step 4: Verify SPN Registration

If using a service account for LDAP, ensure SPN is registered:

```powershell
# Register SPN (run as domain admin)
setspn -A ldap/hostname.domain.com serviceaccount
setspn -A ldap/hostname serviceaccount

# Verify
setspn -L serviceaccount
```

### Step 5: Check for Common Mismatches

| Configuration | Must Match |
|---------------|------------|
| jaas.conf principal | AD UserPrincipalName |
| keytab principal | AD UserPrincipalName |
| Realm in configs | AD Domain (UPPERCASE) |
| Password in keytab | Current AD password |

## Common Mistakes and Solutions

### Mistake 1: Using samAccountName instead of UserPrincipalName

❌ **Wrong**: `principal="serviceaccount"`  
✅ **Correct**: `principal="serviceaccount@REALM.COM"`

### Mistake 2: Lowercase realm

❌ **Wrong**: `serviceaccount@realm.com`  
✅ **Correct**: `serviceaccount@REALM.COM`

### Mistake 3: Domain vs Realm confusion

❌ **Wrong**: `serviceaccount@domain.local`  
✅ **Correct**: `serviceaccount@DOMAIN.LOCAL` (if that's your Kerberos realm)

### Mistake 4: Outdated keytab

If password changed in AD, keytab becomes invalid. Regenerate:

```bash
# On Windows (as domain admin)
ktpass -out new.keytab -princ serviceaccount@REALM.COM -mapuser serviceaccount -pass Password123 -crypto AES256-SHA1

# Or use ktutil on Linux
```

## What Your Teammate Needs to Look For

Based on the diagnostic output, your teammate should:

1. **Find the "KrbAsReq" section** - This shows what's sent to the KDC
   - Look for the principal name being requested
   - Verify it matches AD UserPrincipalName

2. **Check the "Client Principal" in ticket info** - This is what was obtained
   - Must match AD UserPrincipalName exactly

3. **Look for LDAP BER traces** - Shows LDAP communication
   - If Error 49 appears here, it's a principal mismatch

4. **Compare all principal names**:
   - Principal in jaas.conf
   - Principal in keytab (use ktab -l)
   - UserPrincipalName in AD (use Get-ADUser)
   - Principal in Kerberos ticket (from tool output)
   
   **ALL FOUR MUST MATCH EXACTLY**

## Expected Successful Output

When working correctly, you'll see:

```
[4] Authenticating with Kerberos:
>>> KrbAsReq creating message
>>> KrbAsRep cons in KrbAsReq.getReply serviceaccount@REALM.COM
✓ Kerberos authentication successful

[5] Kerberos Ticket Information:
Client Principal: serviceaccount@REALM.COM
Server Principal: krbtgt/REALM.COM@REALM.COM

[6] Attempting LDAP Connection:
✓ Connected successfully!
✓ Search completed. Found 5 results.
```

## Additional Debugging Commands

### Capture network traffic (if needed)
```bash
# Capture Kerberos traffic (port 88)
tcpdump -i any -s 0 -w kerberos.pcap port 88

# Capture LDAPS traffic (port 636)
tcpdump -i any -s 0 -w ldaps.pcap port 636
```

### Enable Java SSL debugging (if SSL issues suspected)
Add to the tool or command line:
```java
System.setProperty("javax.net.debug", "ssl,handshake");
```

## Summary

This tool helps your teammate by:

1. **Showing exactly what principal name is sent to the KDC** - Via Kerberos debug output
2. **Displaying the obtained ticket details** - To verify what was received
3. **Capturing LDAP protocol messages** - To see what's sent to LDAP server
4. **Providing detailed error analysis** - Explaining what Error 49 data 52e means

The most likely issue is that the **UserPrincipalName in Active Directory doesn't match the principal in the keytab file**. The tool's output will make this mismatch obvious.

## Quick Reference: Error Code 49 Sub-codes

| Data Code | Meaning | Common Cause |
|-----------|---------|--------------|
| 52e | Invalid credentials | Wrong password or principal mismatch |
| 525 | User not found | Principal doesn't exist in AD |
| 530 | Not permitted to logon | Account restrictions |
| 531 | Not permitted to logon | Workstation restrictions |
| 532 | Password expired | Password needs reset |
| 533 | Account disabled | Account is disabled in AD |
| 701 | Account expired | Account expiration date passed |
| 773 | User must reset password | Password reset required |
| 775 | Account locked | Too many failed attempts |

Your teammate's error (52e) specifically indicates credential validation failure, almost always due to principal name mismatch or wrong password in keytab.