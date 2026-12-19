import { router } from 'expo-router';
import { useCallback, useState } from 'react';
import { PermissionsAndroid, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import MurmureNative from '@/modules/murmure-native';
import { ModelPicker } from '@/src/components/ModelPicker';
import {
  DialogIllustration,
  HowTo,
  KeyboardIllustration,
  MenuIllustration,
  MiniBubble,
  Preview,
  SettingIllustration,
  StepProgress,
  Tip,
  Why,
} from '@/src/components/OnboardingParts';
import { PrimaryButton } from '@/src/components/PrimaryButton';
import { strings } from '@/src/i18n';
import { nextOnboardingStep, SKIPPABLE_STEPS, type StepId, visibleSteps } from '@/src/onboarding';
import { radius, spacing, useTheme } from '@/src/theme';
import { useEngineReady, usePermissionStatus, useSettings } from '@/src/useNativeState';

const t = strings.onboarding;

/**
 * Premier lancement : une étape par écran, expliquée simplement (pourquoi, comment,
 * ce qu'Android va afficher). Le bouton d'action reste en bas, toujours à portée du pouce.
 */
export default function OnboardingScreen() {
  const theme = useTheme();
  const [status, refreshStatus] = usePermissionStatus();
  const [settings, setSettings] = useSettings();
  const [seenWelcome, setSeenWelcome] = useState(settings.onboardingDone);
  const [skipped, setSkipped] = useState<Set<StepId>>(new Set());
  const [micDenied, setMicDenied] = useState(false);
  // L'aide « paramètres restreints » apparaît après un premier essai dans l'Accessibilité, ou à la demande.
  const [a11yTried, setA11yTried] = useState(false);
  const [showRestricted, setShowRestricted] = useState(false);

  const engine = useEngineReady();
  const step = nextOnboardingStep(status, engine.ready, seenWelcome, skipped);
  // Le modèle compte dans la progression tant qu'il manque, ou s'il vient d'être installé pendant l'onboarding.
  const [needsModel] = useState(!engine.ready);
  const steps = visibleSteps(status.sdkInt, needsModel);
  const index = Math.max(1, steps.indexOf(step) + 1);

  const skip = useCallback(() => setSkipped((prev) => new Set(prev).add(step)), [step]);

  const requestMicrophone = async () => {
    const result = await PermissionsAndroid.request(PermissionsAndroid.PERMISSIONS.RECORD_AUDIO);
    setMicDenied(result === PermissionsAndroid.RESULTS.NEVER_ASK_AGAIN || result === PermissionsAndroid.RESULTS.DENIED);
    refreshStatus();
  };

  const requestNotifications = async () => {
    await PermissionsAndroid.request(PermissionsAndroid.PERMISSIONS.POST_NOTIFICATIONS);
    refreshStatus();
    setSkipped((prev) => new Set(prev).add('notifications'));
  };

  const openAccessibility = () => {
    setA11yTried(true);
    MurmureNative.openAccessibilitySettings();
  };

  const finish = () => {
    setSettings({ onboardingDone: true });
    router.replace('/');
  };

  const restrictedVisible = status.sdkInt >= 33 && (a11yTried || showRestricted);

  let body: React.ReactNode = null;
  let action: { title: string; onPress: () => void } | null = null;
  let secondary: { title: string; onPress: () => void } | null = null;

  switch (step) {
    case 'welcome':
      body = (
        <>
          <Title>{t.welcomeTitle}</Title>
          <Lead>{t.welcomeBody}</Lead>
          <View style={[styles.illustration, { backgroundColor: theme.card }]}>
            <KeyboardIllustration />
          </View>
          <HowTo title={t.howItWorks} steps={t.welcomeHow} />
          <Note>{t.welcomePrivacy}</Note>
          <Note>{t.welcomeSetup}</Note>
        </>
      );
      action = { title: t.start, onPress: () => setSeenWelcome(true) };
      break;
    case 'microphone':
      body = (
        <>
          <Title>{t.micTitle}</Title>
          <Why>{t.micWhy}</Why>
          <HowTo steps={t.micHow} />
          <Preview>
            <DialogIllustration title={t.micPreviewTitle} options={t.micPreviewOptions} />
          </Preview>
          {micDenied ? <Alert>{t.micDenied}</Alert> : null}
        </>
      );
      action = { title: t.micButton, onPress: requestMicrophone };
      if (micDenied) secondary = { title: t.openAppSettings, onPress: () => MurmureNative.openAppDetailsSettings() };
      break;
    case 'notifications':
      body = (
        <>
          <Title>{t.notifTitle}</Title>
          <Why>{t.notifWhy}</Why>
          <HowTo steps={t.notifHow} />
          <Preview>
            <DialogIllustration title={t.notifPreviewTitle} options={t.notifPreviewOptions} />
          </Preview>
        </>
      );
      action = { title: t.notifButton, onPress: requestNotifications };
      break;
    case 'overlay':
      body = (
        <>
          <Title>{t.overlayTitle}</Title>
          <Why>{t.overlayWhy}</Why>
          <HowTo steps={t.overlayHow} />
          <Preview>
            <SettingIllustration label={t.overlayPreview} />
          </Preview>
          <Note>{t.comeBack}</Note>
        </>
      );
      action = { title: t.overlayButton, onPress: () => MurmureNative.openOverlaySettings() };
      break;
    case 'accessibility':
      body = (
        <>
          <Title>{t.a11yTitle}</Title>
          <Why>{t.a11yWhy}</Why>
          <HowTo steps={t.a11yHow} />
          <Preview>
            <SettingIllustration section={t.a11yPreviewSection} label={t.a11yPreviewOn} />
          </Preview>
          <Note>{t.comeBack}</Note>
          {status.sdkInt >= 33 && !restrictedVisible ? (
            <Pressable onPress={() => setShowRestricted(true)} accessibilityRole="button" style={styles.link} hitSlop={8}>
              <Text style={[styles.linkText, { color: theme.accentDark }]}>{t.a11yGreyed}</Text>
            </Pressable>
          ) : null}
          {restrictedVisible ? (
            <View style={[styles.help, { borderColor: theme.accent }]}>
              <Text style={[styles.helpTitle, { color: theme.text }]}>{t.restrictedTitle}</Text>
              <Text style={[styles.lead, { color: theme.textSecondary }]}>{t.restrictedWhy}</Text>
              <HowTo steps={t.restrictedHow} />
              <Preview>
                <MenuIllustration item={t.restrictedPreviewMenu} />
              </Preview>
              <Note>{t.restrictedNote}</Note>
              <PrimaryButton title={t.restrictedButton} variant="secondary" onPress={() => MurmureNative.openAppDetailsSettings()} />
            </View>
          ) : null}
        </>
      );
      action = { title: t.a11yButton, onPress: openAccessibility };
      break;
    case 'model':
      body = (
        <>
          <Title>{t.modelTitle}</Title>
          <Why>{t.modelWhy}</Why>
          <HowTo steps={t.modelHow} />
          <View style={styles.picker}>
            <ModelPicker />
          </View>
        </>
      );
      break;
    case 'done':
      body = (
        <>
          <Title>{t.doneTitle}</Title>
          <Lead>{t.doneBody}</Lead>
          <View style={styles.tips}>
            <Tip icon={<MiniBubble size={32} />}>{t.doneTips[0]}</Tip>
            <Tip icon={<MiniBubble size={32} recording />}>{t.doneTips[1]}</Tip>
            <Tip icon={<View style={[styles.square, { backgroundColor: theme.accent }]} />}>{t.doneTips[2]}</Tip>
            <Tip icon={<Text style={[styles.dragIcon, { color: theme.accent }]}>✥</Text>}>{t.doneTips[3]}</Tip>
          </View>
        </>
      );
      action = { title: t.finish, onPress: finish };
      break;
  }

  return (
    <SafeAreaView style={[styles.safe, { backgroundColor: theme.background }]}>
      <View style={styles.header}>
        <Text style={[styles.brand, { color: theme.accent }]}>{strings.appName}</Text>
        <StepProgress index={index} total={steps.length} />
      </View>
      <ScrollView contentContainerStyle={styles.content}>{body}</ScrollView>
      {action || SKIPPABLE_STEPS.has(step) ? (
        <View style={[styles.footer, { borderTopColor: theme.border, backgroundColor: theme.background }]}>
          {action ? <PrimaryButton title={action.title} onPress={action.onPress} /> : null}
          {secondary ? <PrimaryButton title={secondary.title} variant="secondary" onPress={secondary.onPress} /> : null}
          {SKIPPABLE_STEPS.has(step) ? (
            <Pressable onPress={skip} accessibilityRole="button" style={styles.skip} hitSlop={8}>
              <Text style={[styles.skipText, { color: theme.textSecondary }]}>{t.skip}</Text>
            </Pressable>
          ) : null}
        </View>
      ) : null}
    </SafeAreaView>
  );
}

function Title({ children }: { children: string }) {
  const theme = useTheme();
  return (
    <Text accessibilityRole="header" style={[styles.title, { color: theme.text }]}>
      {children}
    </Text>
  );
}

function Lead({ children }: { children: string }) {
  const theme = useTheme();
  return <Text style={[styles.lead, { color: theme.textSecondary }]}>{children}</Text>;
}

function Note({ children }: { children: string }) {
  const theme = useTheme();
  return <Text style={[styles.note, { color: theme.textSecondary }]}>{children}</Text>;
}

function Alert({ children }: { children: string }) {
  const theme = useTheme();
  return <Text style={[styles.alert, { color: theme.danger, borderColor: theme.danger }]}>{children}</Text>;
}

const styles = StyleSheet.create({
  safe: { flex: 1 },
  header: { paddingHorizontal: spacing.md, paddingTop: spacing.sm, paddingBottom: spacing.sm },
  brand: { fontSize: 22, fontWeight: '800', marginBottom: spacing.sm },
  content: { padding: spacing.md, paddingBottom: spacing.xl },
  title: { fontSize: 27, lineHeight: 33, fontWeight: '800' },
  lead: { fontSize: 16, lineHeight: 23, marginTop: spacing.sm },
  note: { fontSize: 14, lineHeight: 20, marginTop: spacing.md },
  alert: { fontSize: 15, lineHeight: 21, marginTop: spacing.md, borderWidth: 1, borderRadius: radius.md, padding: spacing.md },
  illustration: { borderRadius: radius.lg, padding: spacing.md, marginTop: spacing.lg },
  link: { marginTop: spacing.lg, paddingVertical: spacing.xs },
  linkText: { fontSize: 15, fontWeight: '700', lineHeight: 21 },
  help: { marginTop: spacing.lg, borderWidth: 2, borderRadius: radius.lg, padding: spacing.md },
  helpTitle: { fontSize: 19, fontWeight: '800', lineHeight: 25 },
  picker: { marginTop: spacing.lg },
  tips: { marginTop: spacing.lg },
  square: { width: 22, height: 22, borderRadius: 6 },
  dragIcon: { fontSize: 28, fontWeight: '800' },
  footer: { paddingHorizontal: spacing.md, paddingTop: spacing.xs, paddingBottom: spacing.md, borderTopWidth: StyleSheet.hairlineWidth },
  skip: { alignSelf: 'center', paddingVertical: spacing.sm + 4, paddingHorizontal: spacing.lg },
  skipText: { fontSize: 15, fontWeight: '600' },
});
