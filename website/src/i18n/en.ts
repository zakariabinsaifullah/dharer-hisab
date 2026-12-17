// English text for the whole site. bn.ts must have exactly the same shape.

export type DocBlock =
  | { p: string }
  | { steps: string[] }
  | { list: string[] }
  | { tip: string };

const en = {
  langName: "English",
  otherLangName: "বাংলা",
  appName: "Dharer Hisab",
  appNameAlt: "ধারের হিসাব",

  meta: {
    home: {
      title: "Dharer Hisab · A private ledger for money you lend and borrow",
      description:
        "Keep track of who owes you and whom you owe. Partial repayments, due-date reminders, Bangla and English. No account, no ads, no internet. Android app.",
    },
    docs: { title: "User guide · Dharer Hisab", description: "How to add records, record repayments, set reminders, back up and restore in Dharer Hisab." },
    privacy: { title: "Privacy policy · Dharer Hisab", description: "Dharer Hisab keeps every record on your phone. No account, no analytics, no internet access." },
    contact: { title: "Contact · Dharer Hisab", description: "Questions, bug reports, feature ideas, or join the Dharer Hisab test on Google Play." },
    test: { title: "Join the test · Dharer Hisab", description: "Become a tester for Dharer Hisab on Google Play: send your Gmail, then install the app from the test link or QR code." },
    notFound: { title: "Page not found · Dharer Hisab", description: "This page does not exist." },
  },

  nav: {
    skip: "Skip to content",
    features: "Features",
    privacy: "Privacy",
    docs: "Guide",
    contact: "Contact",
    tester: "Join the test",
    menu: "Menu",
    close: "Close menu",
    switchTo: "বাংলায় দেখুন",
  },

  hero: {
    eyebrow: "For Android · Free · Bangla & English",
    titleA: "Who owes whom,",
    titleB: "always clear.",
    sub: "Dharer Hisab replaces the back page of your notebook. Write down money you lend or borrow, tick off repayments as they come, and get a quiet reminder before a due date. Everything stays on your phone.",
    ctaPrimary: "Join the test",
    ctaSecondary: "See how it works",
    note: "No account. No ads. No internet permission. Android 8.0 and newer.",
    demo: {
      recent: "Just now",
      hint: "Try it: tap the buttons and watch the balance",
      lend: "I lent",
      borrow: "I borrowed",
      repay: "Got repaid",
      getBack: "You will get back",
      pay: "You will pay",
      even: "All square",
      receive: "You will receive",
      payRow: "You will pay",
      repaid: "repaid so far",
      dueSoon: "Due soon",
      remind: "Remind",
      owes: "{who} owes {amt}",
      youOwe: "You owe {who} {amt}",
      daysLeft: "3 days left",
      late: "2 days late",
      notifTitle: "Rahim owes ৳5,000",
      notifBody: "Due tomorrow. Tap to add a repayment.",
      people: ["Rahim", "Nusrat", "Sohan", "Tania", "Karim"],
    },
  },

  facts: [
    "No account needed",
    "No ads, ever",
    "No internet permission",
    "Bangla and English",
    "Bangla digits ৳১২,৫০০",
    "Partial repayments",
    "Due-date reminders",
    "Backup you control",
    "Dark mode",
    "Works fully offline",
  ],

  khata: {
    kicker: "Why this exists",
    title: "The notebook was fine, until it wasn't.",
    sub: "Crossed-out lines, a payment you forgot to write down, a page that went missing. Scroll to see the same page become a ledger that adds itself up.",
    paperTitle: "Dhar khata, 2026",
    lines: [
      { who: "Rahim", what: "lent", amount: 10000, repaid: 5000, note: "gave 5,000 back?" },
      { who: "Nusrat", what: "lent", amount: 3000, repaid: 0, note: "due 13 Dec" },
      { who: "Sohan", what: "borrowed", amount: 8000, repaid: 2000, note: "paid 2,000" },
      { who: "Karim", what: "lent", amount: 7000, repaid: 3000, note: "3,000 back" },
      { who: "Tania", what: "lent", amount: 2000, repaid: 2000, note: "all paid back" },
    ],
    lent: "Lent to {who}",
    borrowed: "Borrowed from {who}",
    left: "left",
    total: "Net: you get back",
    settledStamp: "Settled",
    after: "Every line knows its balance, its due date and its history.",
  },

  features: {
    kicker: "What it does",
    title: "Small app. Everything a lending record needs.",
    cards: {
      reminders: {
        title: "Reminders that respect you",
        body: "A day before, on the due date, and every few days after. Push it to tomorrow, or add the repayment straight from the notification.",
      },
      partial: {
        title: "Paid back in pieces? Fine.",
        body: "Record each repayment with its date and how it came: cash, bKash, bank. The balance and status update themselves.",
        steps: ["Lent ৳10,000", "+ ৳3,000 cash", "+ ৳2,000 bKash", "+ ৳5,000 bank"],
      },
      people: {
        title: "One page per person",
        body: "Everything you have with Rahim, in one place: what is open, what is settled, and the net between you.",
      },
      search: {
        title: "Find any record in a second",
        body: "Search by name, description or note. Filter by lent, borrowed, repayments, active or settled.",
        query: "bazar",
        results: ["Lent to Rahim · bazar", "Rahim paid ৳2,000 · bazar"],
      },
      digits: {
        title: "Your numbers, your way",
        body: "Bangla or English digits, lakh grouping or international. Taka by default, other currencies when you need them.",
      },
      backup: {
        title: "Backups you hold",
        body: "Save one file to your phone or your Drive. Restore shows a preview first and keeps a safety copy. Export to Excel as CSV.",
        file: "dharer-hisab-backup.json",
        checks: ["Checksum verified", "6 people · 24 records", "Safety copy kept"],
      },
      dark: { title: "Easy on the eyes at night", body: "Light, dark, or follow the phone.", toggle: "Switch theme" },
    },
  },

  screens: {
    kicker: "Inside the app",
    title: "Clean screens. No clutter.",
    sub: "Drag to browse. Real screenshots from the app.",
    items: [
      { src: "home-en", caption: "Home: what you will get back and what you will pay" },
      { src: "record", caption: "A record: remaining balance and every repayment" },
      { src: "add", caption: "Add a record in a few taps" },
      { src: "history", caption: "History with search and filters" },
      { src: "home-bn", caption: "Fully in Bangla, with Bangla digits" },
      { src: "people", caption: "People and the net with each" },
      { src: "dark", caption: "Dark mode" },
    ],
  },

  privacy: {
    kicker: "Privacy",
    title: "Your ledger never leaves your phone.",
    sub: "Dharer Hisab does not ask for internet access at all, so it cannot send your records anywhere, even if it wanted to.",
    asks: "What it asks for",
    asksList: [{ name: "Notifications", why: "Only if you turn on reminders" }],
    never: "What it never asks for",
    neverList: ["Internet", "Contacts", "Location", "Photos and files", "Phone calls or SMS", "Your account"],
    link: "Read the full privacy policy",
  },

  steps: {
    kicker: "How it works",
    title: "Three habits. That's it.",
    items: [
      { title: "Write it down", body: "Tap +, pick I lent or I borrowed, choose the person and the amount. Add a due date if there is one." },
      { title: "Tick off repayments", body: "When money comes back, add a repayment. Paid everything? One tap on Paid in full." },
      { title: "Let it remind you", body: "Turn on reminders and the app nudges you before the due date. Nobody else gets a message unless you send one." },
    ],
  },

  faq: {
    kicker: "Questions",
    title: "Good to know",
    items: [
      { q: "Is it free?", a: "Yes. No ads, no subscription, no in-app purchases." },
      { q: "Does it work without internet?", a: "Completely. The app has no internet permission, so it works the same in a village with no signal as it does in Dhaka." },
      { q: "What happens if I lose my phone?", a: "Your records live only on your phone. Make a backup from Settings and keep the file somewhere safe, such as your Google Drive. On a new phone, install the app and restore that file." },
      { q: "Will the people in my records get messages?", a: "Never automatically. The Remind button only opens your phone's share menu with a polite message, and you decide whether to send it." },
      { q: "Can I use dollars or other currencies?", a: "Yes. Taka is the default, and each record can have its own currency. Totals are shown per currency." },
      { q: "When will it be on Google Play?", a: "It is in a closed test now. Google needs at least 12 testers for 14 days before a new developer's app can go public. Join the test and you will help it get there." },
    ],
  },

  tester: {
    kicker: "Early access",
    title: "Help us reach Google Play.",
    body: "New apps on Google Play must be tested by at least 12 people for 14 days. Send us the Gmail address you use on your Android phone and we will add you to the test. You will get the app before anyone else.",
    button: "Email to join the test",
    subject: "I want to test Dharer Hisab",
    mailBody: "Hi! Please add me to the Dharer Hisab test.\n\nGmail address on my Android phone: \nPhone model (optional): \n",
    steps: ["Email us your Gmail", "Accept the invite link", "Install from Google Play"],
    count: "testers needed",
  },

  footer: {
    tagline: "A private ledger for money you lend and borrow. Made in Bangladesh.",
    product: "App",
    help: "Help",
    legal: "Legal",
    privacy: "Privacy policy",
    guide: "User guide",
    contact: "Contact",
    tester: "Join the test",
    faq: "FAQ",
    rights: "Dharer Hisab",
    noTracking: "This website uses no cookies and no tracking.",
  },

  docs: {
    kicker: "User guide",
    title: "How to use Dharer Hisab",
    intro: "Short answers for everything the app does. Use the search to jump straight to what you need.",
    search: "Search the guide",
    noResults: "Nothing found. Try another word, or ask us.",
    onThisPage: "On this page",
    stillStuck: "Still stuck?",
    stillStuckBody: "Write to us and include your phone model.",
    sections: [
      {
        id: "getting-started",
        title: "Getting started",
        blocks: [
          { p: "Dharer Hisab needs Android 8.0 or newer. There is no account to create: open the app, pick your language, and you are ready." },
          { steps: ["Install the app and open it.", "Choose English or বাংলা on the first screen. You can change it later on the Home screen or in Settings.", "Decide whether you want reminders. You can turn them on later too.", "Tap Get started."] },
          { tip: "Everything is saved the moment you tap Save. There is no sync and nothing to log in to." },
        ] as DocBlock[],
      },
      {
        id: "add-record",
        title: "Add a record",
        blocks: [
          { p: "A record is one amount of money that went from you to someone (I lent) or from someone to you (I borrowed)." },
          { steps: ["Tap the green + button in the middle of the bottom bar.", "Choose I lent or I borrowed.", "Type a name, or tap Pick from contacts to choose someone from your phone. If the person is new, the app adds them for you, with their phone number if you give one.", "Enter the amount. Bangla digits work too: ৫০০০.", "Change the date if it did not happen today.", "Open More details to add a due date, a category, a description or notes.", "Tap Save."] },
          { tip: "Turn on Remind me on the form to get a notification before the due date." },
        ] as DocBlock[],
      },
      {
        id: "repayments",
        title: "Record a repayment",
        blocks: [
          { p: "Money often comes back in parts. Add each part as a repayment, and the remaining balance updates itself." },
          { steps: ["Open the record from Home, People or History.", "Tap Add repayment.", "Enter the amount, the date and how it was paid (cash, bKash, bank and so on).", "Tap Save."] },
          { p: "If everything was paid back at once, tap Paid in full: the remaining amount is filled in for you. A fully repaid record shows the Settled status." },
          { tip: "Made a mistake? Open the record and delete the wrong repayment from Repayment history. The balance goes back automatically." },
        ] as DocBlock[],
      },
      {
        id: "statuses",
        title: "What the statuses mean",
        blocks: [
          { list: ["Active: nothing has been repaid yet.", "Partially paid: some, but not all, has come back.", "Settled: the full amount is repaid.", "Overdue: the due date has passed and money is still owed."] },
        ] as DocBlock[],
      },
      {
        id: "people",
        title: "People",
        blocks: [
          { p: "The People tab lists everyone in your records with the net amount between you. Open a person to see all their records, add a phone number or notes, or edit their name." },
          { p: "When everything with someone is settled you can archive them. Archived people are hidden from the list but their history is kept." },
        ] as DocBlock[],
      },
      {
        id: "reminders",
        title: "Reminders",
        blocks: [
          { p: "Once a day, at the time you choose, the app checks your due dates and shows a notification if something needs your attention." },
          { list: ["A day before the due date (you can change how many days).", "On the due date.", "Every few days while it stays overdue."] },
          { p: "From the notification you can tap Add repayment, or Remind tomorrow to hear about it again the next day. Turn reminders on or off, and set the time, in Settings → Reminders." },
          { tip: "On Android 13 and newer the app asks for permission to show notifications the first time you turn on a reminder." },
        ] as DocBlock[],
      },
      {
        id: "remind-someone",
        title: "Remind someone politely",
        blocks: [
          { p: "On Home, records that are due soon have a Remind button. It opens your phone's share menu with a short, polite message. Pick WhatsApp, Messenger, SMS or anything else, and edit the message before you send it." },
          { tip: "The app never sends anything on its own. Nobody sees your records unless you share them." },
        ] as DocBlock[],
      },
      {
        id: "history",
        title: "History and search",
        blocks: [
          { p: "History shows every record and every repayment, grouped by month. Search by a name, a description or a note. Use the chips to show only lent, borrowed, repayments, active or settled items, and the sort button to show oldest first." },
        ] as DocBlock[],
      },
      {
        id: "backup",
        title: "Back up and restore",
        blocks: [
          { p: "Your records exist only on your phone. A backup is a single file you keep wherever you like." },
          { steps: ["Go to Settings → Your data → Back up.", "Choose where to save the file: your phone, Google Drive or anywhere your phone can save to.", "Keep that file safe. Make a new one from time to time."] },
          { p: "To restore, go to Settings → Your data → Restore from backup and pick the file. The app checks the file, shows you what is in it, and asks before replacing anything. It also keeps a safety copy of your current data first." },
          { tip: "Restoring replaces all records on the phone with the ones in the file." },
        ] as DocBlock[],
      },
      {
        id: "export",
        title: "Export to Excel",
        blocks: [
          { p: "Settings → Your data → Export to spreadsheet (CSV) saves a ZIP with two CSV files: your records and your repayments, each with the person's name. They open in Excel, Google Sheets or LibreOffice, with Bangla text intact." },
        ] as DocBlock[],
      },
      {
        id: "settings",
        title: "Language, numbers and theme",
        blocks: [
          { list: ["Language: English or বাংলা. Also on the Home screen switch.", "Digits: Bangla (৳১২,৫০০) or English (৳12,500), or follow the language.", "Grouping: lakh style (1,00,000) or international (100,000).", "Default currency for new records.", "Theme: light, dark or the same as your phone."] },
        ] as DocBlock[],
      },
      {
        id: "battery",
        title: "Reminders not showing up?",
        blocks: [
          { p: "Some phones, especially Xiaomi, Redmi, Poco, Oppo, Realme, Vivo and some Samsung models, stop apps in the background to save battery. That can delay reminders." },
          { steps: ["In the app, open Settings and tap Reminders not arriving? under Reminders.", "Pick your phone brand to see the exact steps.", "Allow the app to run in the background (Autostart or No restrictions).", "Make sure notifications for Dharer Hisab are on in the phone's settings."] },
        ] as DocBlock[],
      },
      {
        id: "delete-data",
        title: "Delete your data",
        blocks: [
          { p: "Uninstalling the app, or clearing its storage in the phone's settings, deletes every record. Without a backup they cannot be recovered. Backup files you saved elsewhere are not touched: delete them yourself if you want them gone." },
        ] as DocBlock[],
      },
    ],
  },

  policy: {
    kicker: "Privacy policy",
    title: "Privacy policy",
    updated: "Last updated",
    tldr: "In short: your records stay on your phone. No account, no ads, no analytics, no internet access.",
    sections: [
      { h: "Summary", p: "Dharer Hisab is a personal record book for money you lend and borrow. Your records stay on your phone. The app has no account, no advertising, no analytics and no internet access." },
      { h: "What the app stores", p: "The people you add (a name and, only if you enter them, a phone number, email and notes), your records and repayments, reminder settings, and app preferences such as language and theme. All of it is stored only on this phone, in the app's private storage." },
      { h: "What the app does not do", p: "The app does not collect, send, sell or share your data. It cannot connect to the internet. It does not read your contacts, photos or files. If you use Pick from contacts, your phone's own contact picker gives the app only the one contact you choose (its name and number), which is saved on this phone like any person you type in. It never contacts the people in your records: reminders are notifications shown only to you, and the Remind button only opens your phone's share menu so that you can send a message yourself." },
      { h: "Backups and exports", p: "When you choose Back up or Export, the app writes a file to the place you pick, such as your phone or a cloud drive. Where that file goes and who can see it is your choice. If Android backup is turned on for your Google account, Android may include this app's data in that backup under Google's privacy policy; you can turn this off in your phone's settings." },
      { h: "Deleting your data", p: "Uninstalling the app or clearing its storage deletes all records from the phone. Without a backup they cannot be recovered. Backup files you saved elsewhere are not deleted automatically; delete them yourself if you no longer want them." },
      { h: "Notifications", p: "If you turn on reminders, the app asks for permission to show notifications. You can turn reminders off at any time in Settings." },
      { h: "Children", p: "The app is meant for adults and is not directed at children." },
      { h: "This website", p: "This website does not use cookies, analytics or any tracking. Our hosting provider, Cloudflare, processes basic technical data such as IP addresses to deliver and protect the site. If you email us, we use your message and address only to reply." },
      { h: "Changes to this policy", p: "If this policy changes, the new version will be published in the app and on this page with a new date." },
      { h: "Contact", p: "Questions or requests:" },
    ],
  },

  contact: {
    kicker: "Contact",
    title: "Talk to us.",
    sub: "A real person reads every email. Bangla or English, both are fine.",
    emailLabel: "Email",
    copy: "Copy",
    copied: "Copied",
    formTitle: "Write a message",
    formNote: "This opens your email app with the message ready. Nothing is sent from this website.",
    name: "Your name",
    topic: "Topic",
    message: "Message",
    phone: "Phone model (helps with bugs)",
    send: "Open in my email app",
    required: "Please write a message first.",
    topics: [
      { id: "question", label: "A question" },
      { id: "bug", label: "Something is not working" },
      { id: "idea", label: "An idea for the app" },
      { id: "tester", label: "I want to join the test" },
      { id: "privacy", label: "Privacy or data request" },
    ],
    cards: [
      { title: "Report a bug", body: "Tell us what you tapped, what you expected and what happened. A screenshot helps a lot." },
      { title: "Suggest a feature", body: "Missing something you used to do in your notebook? We would love to hear it." },
      { title: "Reply time", body: "Usually within two days." },
    ],
  },

  testPage: {
    kicker: "Closed test on Google Play",
    title: "Get Dharer Hisab before everyone else.",
    sub: "The app is in a closed test. Google lets only invited testers install it, and needs at least 12 of them to keep it for 14 days before it can go public.",
    step1: "Send us your Gmail",
    step1Body: "Use the Google account that is signed in to the Play Store on your Android phone. We add it to the tester list, usually within a day, and reply when it is done.",
    step1Button: "Email my Gmail address",
    step2: "Open the test link on your phone",
    step2Body: "Scan the QR code with your phone camera, or tap the button if you are already on your phone. Tap Become a tester.",
    step2Button: "Open the test link",
    step3: "Install from Google Play",
    step3Body: "Then install the app from Google Play like any other app.",
    step3Button: "Open in Google Play",
    step4: "Keep it for 14 days",
    step4Body: "Use it like you would: add a few records, a repayment, turn on a reminder. Please keep the app installed for at least 14 days. Tell us anything that feels wrong.",
    step4Button: "Send feedback",
    scan: "Scan with your phone camera",
    help: "Seeing “item not found” or “not available”?",
    helpItems: [
      "You may not be on the tester list yet. Wait for our reply after step 1.",
      "Check that the Play Store on your phone uses the same Gmail you sent us (profile picture, top right).",
      "Right after we add you, it can take a few hours before the app shows up.",
    ],
  },
  notFound: {
    title: "This page is not in the ledger.",
    body: "The link may be old or mistyped.",
    home: "Go to the home page",
  },
};

export default en;
export type Dict = typeof en;
