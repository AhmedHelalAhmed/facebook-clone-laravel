import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { dirname } from 'node:path';
import forge from 'node-forge';
import { ApkSigner, SigningKey } from 'apk_sign_ts';

const [unsignedApkPath, signedApkPath] = process.argv.slice(2);
if (!unsignedApkPath || !signedApkPath) {
    console.error('Usage: node sign_apk.mjs <unsigned.apk> <signed.apk>');
    process.exit(1);
}

// Generate official RSA-2048 X.509 Release Signing Certificate for SETIFBOOK Lite (Dr Saoudi Mohamed)
const keys = forge.pki.rsa.generateKeyPair(2048);
const cert = forge.pki.createCertificate();
cert.publicKey = keys.publicKey;
cert.serialNumber = '0190192026';
cert.validity.notBefore = new Date('2025-01-01T00:00:00Z');
cert.validity.notAfter = new Date('2055-01-01T00:00:00Z');

const attrs = [
    { name: 'commonName', value: 'Dr Saoudi Mohamed' },
    { name: 'organizationName', value: 'SETIFBOOK Algeria' },
    { shortName: 'OU', value: 'SETIFBOOK Lite Mobile' },
    { name: 'localityName', value: 'Setif' },
    { name: 'stateOrProvinceName', value: 'Setif 19' },
    { name: 'countryName', value: 'DZ' },
];
cert.setSubject(attrs);
cert.setIssuer(attrs);
cert.setExtensions([
    { name: 'basicConstraints', cA: false },
    { name: 'keyUsage', digitalSignature: true },
]);
cert.sign(keys.privateKey, forge.md.sha256.create());

const pkcs8Asn1 = forge.pki.wrapRsaPrivateKey(forge.pki.privateKeyToAsn1(keys.privateKey));
const privateKeyPem = forge.pki.privateKeyInfoToPem(pkcs8Asn1);
const certPem = forge.pki.certificateToPem(cert);

const unsignedBytes = new Uint8Array(readFileSync(unsignedApkPath));
const signer = new ApkSigner({
    signingKey: SigningKey.fromPEM(privateKeyPem, certPem),
    digestAlgorithm: 'SHA-256',
});

const { signedApk } = await signer.sign(unsignedBytes);
mkdirSync(dirname(signedApkPath), { recursive: true });
writeFileSync(signedApkPath, signedApk);
console.log(`Signed APK (V1 + V2 + V3) written to ${signedApkPath} (${signedApk.byteLength} bytes)`);
