import fs from 'node:fs';
import path from 'node:path';

const root = process.cwd();
const androidMain = path.join(root, 'android', 'app', 'src', 'main');
const nativeSrc = path.join(root, 'android-native');

if (!fs.existsSync(androidMain)) {
  console.error('ERROR: android/app/src/main not found. Run `npx cap add android` first.');
  process.exit(1);
}

function copyDir(src, dest) {
  if (!fs.existsSync(src)) return;
  fs.mkdirSync(dest, { recursive: true });
  for (const entry of fs.readdirSync(src, { withFileTypes: true })) {
    const srcPath = path.join(src, entry.name);
    const destPath = path.join(dest, entry.name);
    if (entry.isDirectory()) {
      copyDir(srcPath, destPath);
    } else {
      fs.copyFileSync(srcPath, destPath);
      console.log('Copied:', path.relative(root, destPath));
    }
  }
}

// 1. Copy Java classes (FLAG_SECURE MainActivity + 2 Widgets) & XML resources (Layouts + Backup Rules)
copyDir(path.join(nativeSrc, 'java'), path.join(androidMain, 'java'));
copyDir(path.join(nativeSrc, 'res'), path.join(androidMain, 'res'));

// 2. Patch res/values/strings.xml with widget labels/descriptions
const stringsPath = path.join(androidMain, 'res', 'values', 'strings.xml');
let stringsXml = fs.readFileSync(stringsPath, 'utf8');
const stringEntries = [
  ['widget_due_label', 'BrainForge — Số câu cần ôn'],
  ['widget_due_desc', 'Hiển thị nhanh số câu cần ôn hôm nay, thời gian ước tính và điểm mù.'],
  ['widget_recall_label', 'BrainForge — Thẻ nhắc nhớ xoay vòng'],
  ['widget_recall_desc', 'Xoay vòng từ vựng và khái niệm chuyên môn kèm nút xem đáp án ngay ngoài màn hình chính.']
];
for (const [key, val] of stringEntries) {
  if (!stringsXml.includes(`name="${key}"`)) {
    stringsXml = stringsXml.replace(
      '</resources>',
      `    <string name="${key}">${val}</string>\n</resources>`
    );
  }
}
fs.writeFileSync(stringsPath, stringsXml, 'utf8');
console.log('Patched:', path.relative(root, stringsPath));

// 3. Patch AndroidManifest.xml:
//    - Add xmlns:tools for strict manifest merger overrides
//    - Strip INTERNET & ACCESS_NETWORK_STATE completely (tools:node="remove")
//    - Force allowBackup="false" + fullBackupContent + dataExtractionRules
//    - Add offline notification permissions & 2 Widget receivers
const manifestPath = path.join(androidMain, 'AndroidManifest.xml');
let manifest = fs.readFileSync(manifestPath, 'utf8');

// 3a. Ensure xmlns:tools exists on <manifest>
if (!manifest.includes('xmlns:tools=')) {
  manifest = manifest.replace(
    '<manifest ',
    '<manifest xmlns:tools="http://schemas.android.com/tools" '
  );
}

// 3b. Remove any existing INTERNET / ACCESS_NETWORK_STATE permission declarations
manifest = manifest.replace(
  /[ \t]*<uses-permission[^>]*android:name="android\.permission\.INTERNET"[^>]*\/>\s*/g,
  ''
);
manifest = manifest.replace(
  /[ \t]*<uses-permission[^>]*android:name="android\.permission\.ACCESS_NETWORK_STATE"[^>]*\/>\s*/g,
  ''
);

// 3c. Inject strict tools:node="remove" so no Capacitor AAR/plugin can re-add network permissions
const removedNetPerms = [
  '    <uses-permission android:name="android.permission.INTERNET" tools:node="remove" />',
  '    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" tools:node="remove" />'
].join('\n');

manifest = manifest.replace(
  '<application',
  `${removedNetPerms}\n\n    <application`
);

// 3d. Add offline-only local notification permissions
const offlinePermissions = [
  'android.permission.POST_NOTIFICATIONS',
  'android.permission.RECEIVE_BOOT_COMPLETED',
  'android.permission.VIBRATE'
];
for (const perm of offlinePermissions) {
  if (!manifest.includes(perm)) {
    manifest = manifest.replace(
      '<application',
      `    <uses-permission android:name="${perm}" />\n    <application`
    );
  }
}

// 3e. Harden <application> tag: allowBackup="false", dataExtractionRules, fullBackupContent
manifest = manifest.replace(/<application\b([^>]*)>/s, (fullMatch, attrs) => {
  let cleanAttrs = attrs
    .replace(/\s*android:allowBackup="[^"]*"/g, '')
    .replace(/\s*android:fullBackupContent="[^"]*"/g, '')
    .replace(/\s*android:dataExtractionRules="[^"]*"/g, '')
    .replace(/\s*android:usesCleartextTraffic="[^"]*"/g, '')
    .replace(/\s*tools:replace="[^"]*"/g, '');
  const hardened = [
    'android:allowBackup="false"',
    'android:fullBackupContent="@xml/backup_rules"',
    'android:dataExtractionRules="@xml/data_extraction_rules"',
    'android:usesCleartextTraffic="false"',
    'tools:replace="android:allowBackup"'
  ].join('\n        ');
  return `<application${cleanAttrs}\n        ${hardened}>`;
});

// 3f. Register both Android Home Screen Widgets
const dueReceiver = `
        <receiver
            android:name=".DueCountWidgetProvider"
            android:exported="true"
            android:label="@string/widget_due_label">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
                <action android:name="vn.brainforge.study.ACTION_REFRESH_DUE_WIDGET" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/widget_due_info" />
        </receiver>
`;

const recallReceiver = `
        <receiver
            android:name=".RecallCardWidgetProvider"
            android:exported="true"
            android:label="@string/widget_recall_label">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
                <action android:name="vn.brainforge.study.ACTION_NEXT_RECALL_CARD" />
                <action android:name="vn.brainforge.study.ACTION_TOGGLE_RECALL_ANSWER" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/widget_recall_info" />
        </receiver>
`;

if (!manifest.includes('DueCountWidgetProvider')) {
  manifest = manifest.replace('</application>', `${dueReceiver}\n    </application>`);
}
if (!manifest.includes('RecallCardWidgetProvider')) {
  manifest = manifest.replace('</application>', `${recallReceiver}\n    </application>`);
}

fs.writeFileSync(manifestPath, manifest, 'utf8');
console.log('Patched & hardened:', path.relative(root, manifestPath));
console.log('Air-Gapped security + 2 Widgets + Offline Notifications setup completed.');
