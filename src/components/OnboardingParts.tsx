import type { ReactNode } from 'react';
import { StyleSheet, Text, View } from 'react-native';

import { strings } from '@/src/i18n';
import { radius, spacing, useTheme } from '@/src/theme';

const t = strings.onboarding;
/** Orange du logo à 14 % : fond des éléments mis en avant dans les illustrations. */
const ACCENT_TINT = '#F9731624';

/** Barre de progression en segments : une case par étape montrée sur ce téléphone. */
export function StepProgress({ index, total }: { index: number; total: number }) {
  const theme = useTheme();
  return (
    <View accessible accessibilityLabel={t.stepOf(index, total)}>
      <View style={styles.segments}>
        {Array.from({ length: total }, (_, i) => (
          <View key={i} style={[styles.segment, { backgroundColor: i < index ? theme.accent : theme.border }]} />
        ))}
      </View>
      <Text style={[styles.stepOf, { color: theme.textSecondary }]}>{t.stepOf(index, total)}</Text>
    </View>
  );
}

/** Encadré « Pourquoi ? » : la raison du réglage, en une phrase simple. */
export function Why({ children }: { children: string }) {
  const theme = useTheme();
  return (
    <View style={[styles.why, { backgroundColor: theme.card }]}>
      <Text style={[styles.whyLabel, { color: theme.accentDark }]}>{t.why}</Text>
      <Text style={[styles.body, { color: theme.text }]}>{children}</Text>
    </View>
  );
}

/** Instructions numérotées, une action par ligne. */
export function HowTo({ steps, title = t.how }: { steps: string[]; title?: string }) {
  const theme = useTheme();
  return (
    <View style={styles.block}>
      <Text style={[styles.blockLabel, { color: theme.textSecondary }]}>{title}</Text>
      {steps.map((s, i) => (
        <View key={i} style={styles.howRow}>
          <View style={[styles.howNum, { backgroundColor: theme.accent }]}>
            <Text style={styles.howNumText}>{i + 1}</Text>
          </View>
          <Text style={[styles.body, styles.howText, { color: theme.text }]}>{s}</Text>
        </View>
      ))}
    </View>
  );
}

/** Cadre « Ce que tu vas voir » autour d'une illustration d'écran Android. */
export function Preview({ children }: { children: ReactNode }) {
  const theme = useTheme();
  return (
    <View style={styles.block} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
      <Text style={[styles.blockLabel, { color: theme.textSecondary }]}>{t.youWillSee}</Text>
      <View style={[styles.previewFrame, { borderColor: theme.border, backgroundColor: theme.card }]}>{children}</View>
    </View>
  );
}

/** Petite bulle de Murmini : micro au repos, carré stop pendant l'écoute. */
export function MiniBubble({ recording = false, size = 36 }: { recording?: boolean; size?: number }) {
  const u = size / 36;
  return (
    <View style={[styles.center, { width: size, height: size, borderRadius: size / 2, backgroundColor: recording ? '#D9600F' : '#F97316' }]}>
      {recording ? (
        <>
          <View style={{ position: 'absolute', left: 3 * u, right: 3 * u, height: 1.8 * u, backgroundColor: '#FFFFFF8C', borderRadius: u }} />
          <View style={{ width: 11 * u, height: 11 * u, borderRadius: 3 * u, backgroundColor: '#FFFFFF', borderWidth: 1.4 * u, borderColor: '#D9600F' }} />
        </>
      ) : (
        <View style={styles.center}>
          <View style={{ width: 7 * u, height: 11 * u, borderRadius: 3.5 * u, backgroundColor: '#FFFFFF' }} />
          <View style={{ width: 2 * u, height: 3.5 * u, backgroundColor: '#FFFFFF' }} />
          <View style={{ width: 8 * u, height: 1.8 * u, borderRadius: u, backgroundColor: '#FFFFFF' }} />
        </View>
      )}
    </View>
  );
}

/** Un champ de texte et le haut d'un clavier, avec la bulle à la place du micro. */
export function KeyboardIllustration() {
  const theme = useTheme();
  return (
    <View>
      <View style={[styles.fakeField, { backgroundColor: theme.background, borderColor: theme.border }]}>
        <View style={[styles.cursor, { backgroundColor: theme.accent }]} />
      </View>
      <View style={[styles.keyboard, { backgroundColor: theme.border }]}>
        <View style={styles.toolbar}>
          {[38, 52, 30].map((w, i) => (
            <View key={i} style={[styles.suggestion, { width: w, backgroundColor: theme.textSecondary }]} />
          ))}
          <View style={{ flex: 1 }} />
          <MiniBubble size={28} />
        </View>
        {[10, 9, 7].map((n, row) => (
          <View key={row} style={styles.keyRow}>
            {Array.from({ length: n }, (_, i) => (
              <View key={i} style={[styles.key, { backgroundColor: theme.background }]} />
            ))}
          </View>
        ))}
      </View>
    </View>
  );
}

/** Fenêtre d'autorisation Android, avec le bon choix mis en avant. */
export function DialogIllustration({ title, options }: { title: string; options: string[] }) {
  const theme = useTheme();
  return (
    <View style={[styles.dialog, { backgroundColor: theme.background }]}>
      <Text style={[styles.dialogTitle, { color: theme.text }]}>{title}</Text>
      {options.map((o, i) => (
        <View
          key={o}
          style={[styles.dialogOption, i === 0 ? { backgroundColor: ACCENT_TINT, borderColor: theme.accent } : { backgroundColor: theme.card, borderColor: 'transparent' }]}>
          <Text style={[styles.dialogOptionText, { color: theme.text, fontWeight: i === 0 ? '700' : '400' }]}>{o}</Text>
          {i === 0 ? <Text style={[styles.pick, { color: theme.accentDark }]}>← {t.pickThis}</Text> : null}
        </View>
      ))}
    </View>
  );
}

/** Ligne de réglage Android avec l'interrupteur à activer. */
export function SettingIllustration({ section, label }: { section?: string; label: string }) {
  const theme = useTheme();
  return (
    <View style={[styles.dialog, { backgroundColor: theme.background }]}>
      {section ? <Text style={[styles.settingSection, { color: theme.accentDark }]}>{section}</Text> : null}
      <View style={styles.appRow}>
        <MiniBubble size={30} />
        <Text style={[styles.appName, { color: theme.text }]}>{strings.appName}</Text>
      </View>
      <View style={[styles.toggleRow, { backgroundColor: ACCENT_TINT, borderColor: theme.accent }]}>
        <Text style={[styles.dialogOptionText, { color: theme.text, flex: 1 }]}>{label}</Text>
        <View style={[styles.toggle, { backgroundColor: theme.accent }]}>
          <View style={styles.knob} />
        </View>
      </View>
    </View>
  );
}

/** Fiche de l'appli : le menu ⋮ et l'option qui débloque l'accessibilité. */
export function MenuIllustration({ item }: { item: string }) {
  const theme = useTheme();
  return (
    <View style={[styles.dialog, { backgroundColor: theme.background }]}>
      <View style={styles.appRow}>
        <MiniBubble size={30} />
        <Text style={[styles.appName, { color: theme.text, flex: 1 }]}>{strings.appName}</Text>
        <View style={[styles.dots, { borderColor: theme.accent, backgroundColor: ACCENT_TINT }]}>
          <Text style={[styles.dotsText, { color: theme.text }]}>⋮</Text>
        </View>
      </View>
      <View style={[styles.menu, { backgroundColor: theme.card, borderColor: theme.accent }]}>
        <Text style={[styles.dialogOptionText, { color: theme.text, fontWeight: '700' }]}>{item}</Text>
      </View>
    </View>
  );
}

/** Conseil d'utilisation avec une petite bulle à gauche. */
export function Tip({ icon, children }: { icon: ReactNode; children: string }) {
  const theme = useTheme();
  return (
    <View style={styles.tip}>
      <View style={styles.tipIcon}>{icon}</View>
      <Text style={[styles.body, styles.howText, { color: theme.text }]}>{children}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  center: { alignItems: 'center', justifyContent: 'center' },
  segments: { flexDirection: 'row', gap: 4 },
  segment: { flex: 1, height: 4, borderRadius: 2 },
  stepOf: { fontSize: 13, marginTop: spacing.xs },
  body: { fontSize: 16, lineHeight: 23 },
  why: { borderRadius: radius.md, padding: spacing.md, marginTop: spacing.md },
  whyLabel: { fontSize: 13, fontWeight: '700', marginBottom: spacing.xs, textTransform: 'uppercase', letterSpacing: 0.6 },
  block: { marginTop: spacing.lg },
  blockLabel: { fontSize: 13, fontWeight: '700', textTransform: 'uppercase', letterSpacing: 0.6, marginBottom: spacing.sm },
  howRow: { flexDirection: 'row', alignItems: 'flex-start', marginBottom: spacing.sm + 2 },
  howNum: { width: 26, height: 26, borderRadius: 13, alignItems: 'center', justifyContent: 'center', marginRight: spacing.sm + 4, marginTop: -1 },
  howNumText: { color: '#FFFFFF', fontWeight: '800', fontSize: 14 },
  howText: { flex: 1 },
  previewFrame: { borderRadius: radius.lg, borderWidth: StyleSheet.hairlineWidth, padding: spacing.md },
  fakeField: { height: 40, borderRadius: 20, borderWidth: 1, marginBottom: spacing.sm, justifyContent: 'center', paddingHorizontal: spacing.md },
  cursor: { width: 2, height: 18 },
  keyboard: { borderRadius: radius.sm, padding: 6 },
  toolbar: { flexDirection: 'row', alignItems: 'center', gap: 10, height: 36, paddingHorizontal: 4, marginBottom: 4 },
  suggestion: { height: 6, borderRadius: 3, opacity: 0.45 },
  keyRow: { flexDirection: 'row', justifyContent: 'center', gap: 4, marginBottom: 4 },
  key: { width: 22, height: 26, borderRadius: 4 },
  dialog: { borderRadius: radius.md, padding: spacing.md },
  dialogTitle: { fontSize: 15, fontWeight: '600', textAlign: 'center', marginBottom: spacing.sm + 4, lineHeight: 21 },
  dialogOption: { borderRadius: radius.lg, borderWidth: 2, paddingVertical: 10, paddingHorizontal: spacing.md, marginTop: 6, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  dialogOptionText: { fontSize: 14, lineHeight: 19, flexShrink: 1 },
  pick: { fontSize: 12, fontWeight: '800', marginLeft: spacing.sm },
  settingSection: { fontSize: 12, fontWeight: '700', marginBottom: spacing.sm },
  appRow: { flexDirection: 'row', alignItems: 'center', gap: spacing.sm + 4, marginBottom: spacing.sm + 4 },
  appName: { fontSize: 16, fontWeight: '600' },
  toggleRow: { flexDirection: 'row', alignItems: 'center', borderRadius: radius.md, borderWidth: 2, padding: spacing.sm + 4, gap: spacing.sm },
  toggle: { width: 40, height: 24, borderRadius: 12, padding: 3, alignItems: 'flex-end' },
  knob: { width: 18, height: 18, borderRadius: 9, backgroundColor: '#FFFFFF' },
  dots: { width: 34, height: 34, borderRadius: 17, borderWidth: 2, alignItems: 'center', justifyContent: 'center' },
  dotsText: { fontSize: 20, fontWeight: '800', lineHeight: 24 },
  menu: { alignSelf: 'flex-end', borderRadius: radius.sm, borderWidth: 2, paddingVertical: 10, paddingHorizontal: spacing.md, maxWidth: '85%' },
  tip: { flexDirection: 'row', alignItems: 'center', marginBottom: spacing.md },
  tipIcon: { width: 40, alignItems: 'center', marginRight: spacing.sm + 4 },
});
