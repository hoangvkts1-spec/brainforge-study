import fs from 'node:fs';
import path from 'node:path';

const root = process.cwd();
const mergedCandidates = [
  path.join(root, 'android/app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml'),
  path.join(root, 'android/app/build/intermediates/merged_manifest/debug/AndroidManifest.xml'),
  path.join(root, 'android/app/build/intermediates/merged_manifests/debug/AndroidManifest.xml')
];

let mergedPath = mergedCandidates.find(p => fs.existsSync(p));
if (!mergedPath) {
  // Fallback recursive search under intermediates/merged_manifest*
  const inter = path.join(root, 'android/app/build/intermediates');
  const walk = (dir) => {
    if (!fs.existsSync(dir)) return null;
    for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
      const full = path.join(dir, e.name);
      if (e.isDirectory() && e.name.includes('merged_manifest')) {
        const found = walk(full);
        if (found) return found;
      } else if (e.isFile() && e.name === 'AndroidManifest.xml' && full.includes('merged_manifest')) {
        return full;
      }
    }
    return null;
  };
  mergedPath = walk(inter);
}

if (!mergedPath) {
  console.error('ERROR: Could not locate merged AndroidManifest.xml after build.');
  process.exit(1);
}

const xml = fs.readFileSync(mergedPath, 'utf8');
console.log('Inspecting final merged manifest:', path.relative(root, mergedPath));

const checks = [
  {
    name: 'No INTERNET permission',
    pass: !xml.includes('android.permission.INTERNET')
  },
  {
    name: 'No ACCESS_NETWORK_STATE permission',
    pass: !xml.includes('android.permission.ACCESS_NETWORK_STATE')
  },
  {
    name: 'android:allowBackup="false"',
    pass: xml.includes('android:allowBackup="false"')
  },
  {
    name: 'android:dataExtractionRules configured',
    pass: xml.includes('android:dataExtractionRules="@xml/data_extraction_rules"')
  },
  {
    name: 'DueCountWidgetProvider registered',
    pass: xml.includes('DueCountWidgetProvider')
  },
  {
    name: 'RecallCardWidgetProvider registered',
    pass: xml.includes('RecallCardWidgetProvider')
  }
];

let allPass = true;
for (const c of checks) {
  console.log(`  [${c.pass ? 'PASS' : 'FAIL'}] ${c.name}`);
  if (!c.pass) allPass = false;
}

const mainJava = fs.readFileSync(
  path.join(root, 'android/app/src/main/java/vn/brainforge/study/MainActivity.java'),
  'utf8'
);
const flagSecureOk = mainJava.includes('FLAG_SECURE');
console.log(`  [${flagSecureOk ? 'PASS' : 'FAIL'}] FLAG_SECURE in MainActivity.java`);
if (!flagSecureOk) allPass = false;

if (!allPass) {
  console.error('SECURITY VERIFICATION FAILED!');
  process.exit(1);
}
console.log('ALL AIR-GAPPED SECURITY CHECKS PASSED!');
