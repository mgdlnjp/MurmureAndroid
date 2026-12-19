import { getLocales } from 'expo-localization';

export type UiLanguage = 'fr' | 'en';

/** FR si la première langue du téléphone commence par « fr », sinon EN (même règle que l'app macOS). */
export function pickLanguage(languageCode: string | null | undefined): UiLanguage {
  return (languageCode ?? '').toLowerCase().startsWith('fr') ? 'fr' : 'en';
}

function detectLanguage(): UiLanguage {
  try {
    return pickLanguage(getLocales()[0]?.languageCode);
  } catch {
    return 'en';
  }
}

export const uiLanguage: UiLanguage = detectLanguage();
export const isFrench: boolean = uiLanguage === 'fr';

export function L(fr: string, en: string): string {
  return isFrench ? fr : en;
}

/** Chaînes UI centralisées (FR / EN). */
export const strings = {
  appName: 'Murmini',
  tagline: L('Tu parles. Murmini écrit.', 'You speak. Murmini writes.'),
  tabs: {
    home: L('Accueil', 'Home'),
    history: L('Historique', 'History'),
    settings: L('Réglages', 'Settings'),
  },
  home: {
    status: L('État', 'Status'),
    service: L("Service d'accessibilité", 'Accessibility service'),
    model: L('Modèle Whisper', 'Whisper model'),
    engine: L('Moteur vocal', 'Speech engine'),
    engineAndroid: L('Rapide (téléphone)', 'Fast (phone)'),
    engineWhisper: L('Whisper', 'Whisper'),
    microphone: L('Micro', 'Microphone'),
    bubble: L('Bulle', 'Bubble'),
    enabled: L('Activée', 'On'),
    disabled: L('Désactivée', 'Off'),
    active: L('Actif', 'On'),
    inactive: L('Inactif', 'Off'),
    ready: L('Prêt', 'Ready'),
    missing: L('À télécharger', 'Not downloaded'),
    granted: L('Autorisé', 'Allowed'),
    denied: L('Refusé', 'Denied'),
    allReady: L(
      'Tout est prêt : ouvre n’importe quelle app, touche un champ de texte, puis la bulle orange.',
      'All set: open any app, tap a text field, then the orange bubble.'
    ),
    finishSetup: L('Terminer la configuration', 'Finish setup'),
    manageModel: L('Gérer le modèle', 'Manage model'),
    howTo: L(
      'Touche la bulle pour parler, touche-la à nouveau pour insérer le texte. Appui long pendant l’écoute pour annuler.',
      'Tap the bubble to speak, tap it again to insert the text. Long press while listening to cancel.'
    ),
    privacy: L(
      'Tout reste sur ton téléphone : la transcription est 100 % locale.',
      'Everything stays on your phone: transcription is 100% local.'
    ),
  },
  history: {
    search: L('Rechercher…', 'Search…'),
    empty: L('Aucune dictée pour le moment.', 'No dictations yet.'),
    noResult: L('Aucun résultat.', 'No results.'),
    copy: L('Copier', 'Copy'),
    copied: L('Copié', 'Copied'),
    delete: L('Supprimer', 'Delete'),
    clearAll: L('Tout effacer', 'Clear all'),
    clearTitle: L("Effacer l'historique ?", 'Clear history?'),
    clearMessage: L('Toutes les dictées seront supprimées de ce téléphone.', 'All dictations will be deleted from this phone.'),
    cancel: L('Annuler', 'Cancel'),
    words: (n: number) => (isFrench ? `${n} mot${n > 1 ? 's' : ''}` : `${n} word${n === 1 ? '' : 's'}`),
    outcome: {
      SET_TEXT: L('Inséré', 'Inserted'),
      PASTED: L('Collé', 'Pasted'),
      CLIPBOARD_ONLY: L('Presse-papiers', 'Clipboard'),
      NOTHING: L('Non inséré', 'Not inserted'),
    },
  },
  settings: {
    bubble: L('Bulle flottante', 'Floating bubble'),
    bubbleHint: L('Affiche la bulle quand un champ de texte est actif.', 'Shows the bubble when a text field is active.'),
    language: L('Langue de dictée', 'Dictation language'),
    languageAuto: L('Auto (FR/EN)', 'Auto (FR/EN)'),
    languageFr: L('Français', 'French'),
    languageEn: L('Anglais', 'English'),
    languageHint: L(
      'Une langue fixe est plus rapide (pas de détection). Murmini ne traduit jamais.',
      'A fixed language is faster (no detection). Murmini never translates.'
    ),
    engine: L('Moteur vocal', 'Speech engine'),
    engineAuto: L('Auto', 'Auto'),
    engineAndroid: L('Rapide', 'Fast'),
    engineWhisper: L('Whisper', 'Whisper'),
    engineHint: L(
      'Auto prend toujours le plus rapide : le moteur vocal du téléphone, sur l’appareil (texte en direct), sinon Whisper. Rien n’est envoyé en ligne.',
      'Auto always picks the fastest: the phone’s own speech engine, on the device (live text), otherwise Whisper. Nothing is sent online.'
    ),
    engineUnavailable: L(
      'Le moteur rapide n’est pas disponible sur ce téléphone (Android 12+ et pack vocal hors ligne requis) : Whisper sera utilisé.',
      'The fast engine is not available on this phone (Android 12+ and an offline speech pack required): Whisper will be used.'
    ),
    model: L('Modèle', 'Model'),
    permissions: L('Autorisations', 'Permissions'),
    about: L('À propos', 'About'),
    aboutText: L(
      'Murmini transcrit ta voix avec Whisper (whisper.cpp), entièrement sur ton téléphone. Aucune donnée ne quitte l’appareil : la seule connexion sert à télécharger le modèle.',
      'Murmini transcribes your voice with Whisper (whisper.cpp), entirely on your phone. No data leaves the device: the only connection is used to download the model.'
    ),
    version: L('Version', 'Version'),
  },
  model: {
    title: L('Modèle Whisper', 'Whisper model'),
    intro: L(
      'Choisis le modèle utilisé pour la transcription. Small est plus précis, Base plus léger et plus rapide.',
      'Choose the transcription model. Small is more accurate, Base is lighter and faster.'
    ),
    mobileData: L(
      'Téléchargement volumineux : privilégie le Wi-Fi.',
      'Large download: prefer Wi-Fi.'
    ),
    download: L('Télécharger', 'Download'),
    resume: L('Reprendre', 'Resume'),
    cancel: L('Annuler', 'Cancel'),
    delete: L('Supprimer', 'Delete'),
    select: L('Utiliser', 'Use'),
    selected: L('Utilisé', 'In use'),
    installed: L('Installé', 'Installed'),
    required: L(
      'Le modèle sélectionné n’est pas installé : télécharge-le ou choisis-en un autre.',
      'The selected model is not installed: download it or pick another one.'
    ),
    deleteTitle: L('Supprimer le modèle ?', 'Delete model?'),
    errors: {
      NETWORK: L('Erreur réseau : le téléchargement reprendra où il s’est arrêté.', 'Network error: the download will resume where it stopped.'),
      CHECKSUM: L('Fichier corrompu (empreinte invalide) : recommence le téléchargement.', 'Corrupted file (checksum mismatch): please download again.'),
      INSUFFICIENT_STORAGE: L('Espace de stockage insuffisant.', 'Not enough storage space.'),
      CANCELLED: L('Téléchargement annulé.', 'Download cancelled.'),
      UNKNOWN: L('Le téléchargement a échoué.', 'Download failed.'),
    },
  },
  onboarding: {
    next: L('Continuer', 'Continue'),
    skip: L('Plus tard', 'Later'),
    stepOf: (i: number, n: number) => L(`Étape ${i} sur ${n}`, `Step ${i} of ${n}`),
    why: L('Pourquoi ?', 'Why?'),
    how: L('Comment faire', 'How to do it'),
    howItWorks: L('Comment ça marche', 'How it works'),
    youWillSee: L('Ce que tu vas voir', 'What you will see'),
    pickThis: L('Choisis ça', 'Pick this'),
    done: L('Fait', 'Done'),
    comeBack: L('Quand c’est fait, reviens simplement dans Murmini : l’étape suivante s’affiche toute seule.', 'Once done, just come back to Murmini: the next step appears on its own.'),
    welcomeTitle: L('Dicte au lieu de taper', 'Dictate instead of typing'),
    welcomeBody: L(
      'Murmini ajoute une petite bulle sur ton clavier, dans toutes tes apps : WhatsApp, SMS, e-mails, notes…',
      'Murmini adds a small bubble to your keyboard, in all your apps: WhatsApp, texts, email, notes…'
    ),
    welcomeHow: [
      L('Touche un champ pour écrire : la bulle orange apparaît sur le clavier.', 'Tap a field to write: the orange bubble appears on the keyboard.'),
      L('Touche la bulle et parle normalement.', 'Tap the bubble and speak normally.'),
      L('Touche le carré : ton texte s’écrit tout seul.', 'Tap the square: your text writes itself.'),
    ],
    welcomePrivacy: L(
      'Ta voix reste sur ton téléphone. Rien n’est envoyé sur Internet.',
      'Your voice stays on your phone. Nothing is sent over the internet.'
    ),
    welcomeSetup: L(
      'Avant de commencer, il y a quelques autorisations à donner, environ 2 minutes. On t’explique chaque écran.',
      'Before you start, there are a few permissions to give, about 2 minutes. We explain every screen.'
    ),
    start: L('C’est parti', 'Let’s go'),
    micTitle: L('Laisse Murmini t’entendre', 'Let Murmini hear you'),
    micWhy: L(
      'Pour transformer ta voix en texte, Murmini doit utiliser le micro, seulement quand tu touches la bulle. Ta voix n’est jamais enregistrée ni envoyée.',
      'To turn your voice into text, Murmini needs the microphone, only when you tap the bubble. Your voice is never saved or sent.'
    ),
    micHow: [
      L('Touche le bouton orange en bas.', 'Tap the orange button below.'),
      L('Une fenêtre d’Android s’ouvre : choisis « Pendant l’utilisation de l’appli ».', 'An Android window opens: choose “While using the app”.'),
    ],
    micPreviewTitle: L('Autoriser Murmini à enregistrer de l’audio ?', 'Allow Murmini to record audio?'),
    micPreviewOptions: [
      L('Pendant l’utilisation de l’appli', 'While using the app'),
      L('Uniquement cette fois-ci', 'Only this time'),
      L('Ne pas autoriser', 'Don’t allow'),
    ],
    micButton: L('Autoriser le micro', 'Allow microphone'),
    micDenied: L(
      'Le micro a été refusé. Pas de souci : ouvre les paramètres de Murmini, touche « Autorisations », puis « Micro », et choisis « Autoriser ».',
      'The microphone was denied. No problem: open Murmini’s settings, tap “Permissions”, then “Microphone”, and choose “Allow”.'
    ),
    openAppSettings: L('Ouvrir les paramètres de Murmini', 'Open Murmini settings'),
    notifTitle: L('Savoir quand Murmini écoute', 'Know when Murmini is listening'),
    notifWhy: L(
      'Pendant que tu parles, une petite notification « Murmini écoute… » reste en haut de l’écran. Tu sais toujours quand le micro est allumé. Murmini ne t’envoie aucune autre notification.',
      'While you speak, a small “Murmini is listening…” notification stays at the top of the screen. You always know when the microphone is on. Murmini sends no other notifications.'
    ),
    notifHow: [
      L('Touche le bouton orange en bas.', 'Tap the orange button below.'),
      L('Dans la fenêtre d’Android, choisis « Autoriser ».', 'In the Android window, choose “Allow”.'),
    ],
    notifPreviewTitle: L('Autoriser Murmini à vous envoyer des notifications ?', 'Allow Murmini to send you notifications?'),
    notifPreviewOptions: [L('Autoriser', 'Allow'), L('Ne pas autoriser', 'Don’t allow')],
    notifButton: L('Autoriser les notifications', 'Allow notifications'),
    overlayTitle: L('Garder le micro actif partout', 'Keep the microphone working everywhere'),
    overlayWhy: L(
      'Android coupe parfois le micro des apps qui ne sont pas au premier plan. Ce réglage lui dit que la bulle de Murmini a le droit de rester à l’écran, et le micro fonctionne alors dans toutes tes apps.',
      'Android sometimes cuts the microphone of apps that are not in front. This setting tells it that Murmini’s bubble may stay on screen, so the microphone works in all your apps.'
    ),
    overlayHow: [
      L('Touche le bouton orange en bas.', 'Tap the orange button below.'),
      L('Android ouvre la liste des applis. Si besoin, touche Murmini.', 'Android opens the list of apps. If needed, tap Murmini.'),
      L('Active l’interrupteur « Autoriser l’affichage par-dessus d’autres applis ».', 'Turn on the switch “Allow display over other apps”.'),
      L('Reviens ici avec la flèche ou le geste retour.', 'Come back here with the back arrow or gesture.'),
    ],
    overlayPreview: L('Autoriser l’affichage par-dessus d’autres applis', 'Allow display over other apps'),
    overlayButton: L('Ouvrir le réglage', 'Open the setting'),
    a11yTitle: L('Laisse Murmini écrire pour toi', 'Let Murmini type for you'),
    a11yWhy: L(
      'C’est le réglage le plus important : il permet à la bulle de savoir où tu écris et d’y mettre ton texte. Android le range dans « Accessibilité ». Le message d’Android fait un peu peur, mais Murmini ne lit pas tes conversations, ignore les mots de passe et n’envoie rien.',
      'This is the most important setting: it lets the bubble know where you are typing and put your text there. Android files it under “Accessibility”. Android’s warning sounds scary, but Murmini does not read your conversations, ignores passwords and sends nothing.'
    ),
    a11yHow: [
      L('Touche le bouton orange en bas : les réglages d’Accessibilité s’ouvrent.', 'Tap the orange button below: Accessibility settings open.'),
      L('Descends et touche « Applications téléchargées » (ou « Applications installées »).', 'Scroll down and tap “Downloaded apps” (or “Installed apps”).'),
      L('Touche Murmini, puis active l’interrupteur.', 'Tap Murmini, then turn on the switch.'),
      L('Confirme avec « Autoriser ».', 'Confirm with “Allow”.'),
    ],
    a11yPreviewSection: L('Applications téléchargées', 'Downloaded apps'),
    a11yPreviewOn: L('Utiliser Murmini', 'Use Murmini'),
    a11yButton: L('Ouvrir l’Accessibilité', 'Open Accessibility'),
    a11yGreyed: L('Android affiche « Accès refusé », « Paramètre restreint » ou un interrupteur grisé ?', 'Android shows “Access denied”, “Restricted setting” or a greyed-out switch?'),
    restrictedTitle: L('Android bloque l’interrupteur ? C’est normal', 'Android blocks the switch? That’s normal'),
    restrictedWhy: L(
      'Par prudence, Android bloque ce réglage pour les applis qui ne viennent pas du Play Store, avec un message qui parle d’« informations financières et personnelles ». Murmini n’y touche pas. Tu peux le débloquer en quelques secondes, une seule fois.',
      'To be safe, Android blocks this setting for apps that don’t come from the Play Store. You can unlock it in a few seconds, once.'
    ),
    restrictedHow: [
      L('Touche le bouton ci-dessous : la fiche de Murmini s’ouvre.', 'Tap the button below: Murmini’s info page opens.'),
      L('Touche les trois petits points ⋮ en haut à droite.', 'Tap the three dots ⋮ at the top right.'),
      L('Choisis « Autoriser les paramètres restreints » et confirme avec ton code ou ton empreinte.', 'Choose “Allow restricted settings” and confirm with your PIN or fingerprint.'),
      L('Reviens ici et touche à nouveau « Ouvrir l’Accessibilité » : l’interrupteur marche maintenant.', 'Come back here and tap “Open Accessibility” again: the switch now works.'),
    ],
    restrictedNote: L(
      'Tu ne vois pas les trois points ? Essaie d’abord d’activer Murmini une fois dans l’Accessibilité : Android ne les affiche qu’après cette tentative.',
      'Can’t see the three dots? First try to turn Murmini on once in Accessibility: Android only shows them after that attempt.'
    ),
    restrictedPreviewMenu: L('Autoriser les paramètres restreints', 'Allow restricted settings'),
    restrictedButton: L('Ouvrir la fiche de Murmini', 'Open Murmini’s info page'),
    modelTitle: L('Dernière étape : apprendre ta langue', 'Last step: learn your language'),
    modelWhy: L(
      'Pour comprendre ta voix sans Internet, Murmini a besoin d’un fichier de langue. Il se télécharge une seule fois.',
      'To understand your voice without the internet, Murmini needs a language file. It downloads only once.'
    ),
    modelHow: [
      L('Connecte-toi au Wi-Fi si possible.', 'Connect to Wi-Fi if you can.'),
      L('Touche « Télécharger » sur la version recommandée.', 'Tap “Download” on the recommended version.'),
      L('Patiente pendant le téléchargement. Tu peux quitter l’app, il reprendra où il s’est arrêté.', 'Wait for the download. You can leave the app, it resumes where it stopped.'),
    ],
    doneTitle: L('C’est prêt !', 'All set!'),
    doneBody: L('Voici comment t’en servir au quotidien.', 'Here is how to use it every day.'),
    doneTips: [
      L('Touche un champ de texte dans n’importe quelle app : la bulle orange apparaît sur ton clavier, à droite.', 'Tap a text field in any app: the orange bubble appears on your keyboard, on the right.'),
      L('Touche la bulle et parle. L’onde bouge pendant que Murmini t’écoute.', 'Tap the bubble and speak. The wave moves while Murmini listens.'),
      L('Touche le carré : ton texte s’écrit là où tu étais.', 'Tap the square: your text appears where you were typing.'),
      L('Appui long sur la bulle pour annuler. Fais-la glisser pour la déplacer.', 'Long press the bubble to cancel. Drag it to move it.'),
    ],
    finish: L('Commencer à dicter', 'Start dictating'),
  },
};
