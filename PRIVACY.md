# Karvo privacy policy

*Last updated: 27 December 2026 (usage statistics on iPhone)* · [Italiano](#informativa-sulla-privacy-di-karvo)

Karvo is an app for ski instructors to log their lesson hours. It is developed by RexSAS. Karvo has **no accounts and
no ads**. Everything you enter stays on your phone, unless you choose to link a PC (see *Linking a PC*) or,
on iPhone, to turn on the online backup (see *Online backup*). On iPhone, once you accept, Karvo sends us usage statistics about its settings,
never what you enter (see *Usage statistics*). The Android app sends none.

## What Karvo stores, and where

- **Lessons**: student names, dates, durations, notes, your hourly rates, paid months and your settings. They are stored
  only inside the app on your phone. We never receive them.
- **Moments**: photos and videos you take with Karvo's camera are saved in your phone's gallery, in a *Karvo* album.
  From there they are handled like any other photo, including your gallery's own cloud backup if you turned it on.
- **Athletes** (only if you switch it on in Settings): your athletes' names, birth years, sections and notes, your
  training sessions with attendance, and race results. They are stored only inside the app on your phone. Videos of your
  athletes are saved in your phone's gallery, in *Movies/Karvo Athletes*, one folder per athlete. The results PDF or
  the photos of a results sheet you import are kept inside the app with their race.
- **Backups**: Karvo keeps its automatic and manual backups inside the app's private storage on your phone.
- **CSV files and shared moments**: when you export a CSV or share a moment, it goes only where you choose to save or
  send it.
- **Android backup**: if Android's own backup is on for your phone, Android may include Karvo's data in your Google
  account backup so it can be restored on a new phone. That backup is run by Google under your account; we can't
  access it. You can turn it off in your phone's settings.

## Permissions

- **Camera and microphone**: only to take moments, athletes' videos and photos of race results, and only while
  Karvo's camera is open. Sound is recorded only
  for videos; if you refuse the microphone, videos are silent.
- **Fingerprint or face unlock**: handled entirely by Android. Karvo only learns whether the unlock succeeded and never
  sees your fingerprint or face data.
- **Storage** (Android 9 and older): only to save moments to the gallery.

## Internet

- Both Android versions use the internet only for the optional PC link below, for **Report a problem** when you press Send, and for
  what is listed here. The iPhone app also uses it for the online backup and the usage statistics below.
- **Report a problem** (Settings) sends the title and text you write, the Karvo version and your phone model (or
  browser on karvo.rxsas.it) through `link.rxsas.it` to GitHub, where it becomes a **public issue** on
  github.com/RexSAS/Karvo. No lessons are sent. To limit spam, the relay keeps a hash of your IP address for 24 hours.
  "Send by email instead" opens your mail app and sends nothing by itself. **My reports** remembers the numbers of the
  reports you sent (on your device only) and reads their status and answers from GitHub through `link.rxsas.it`, also when you open Karvo, to tell you about a new answer; only the report number is sent. On Android you can **reply** to your own open
  reports: the reply goes the same way and is public too. A random reply key, kept on your phone (the relay keeps only
  its hash), makes sure only you can reply to your reports. To have a report (and its replies) deleted, write to the
  address under *Changes and contact* with its number or title, and we delete the issue on GitHub.
- **Reading race results from photos** happens on your phone, with Google's ML Kit text recognition: the photos and
  the text read from them are never sent. Like all ML Kit libraries, it sends Google diagnostic and usage information
  about itself (for example the phone model, Android version and how long a reading took), as described in
  [ML Kit's data disclosure](https://developers.google.com/ml-kit/android-data-disclosure). Results PDFs are read by
  Karvo itself, offline.
- The **GitHub version** checks GitHub (`api.github.com`) for a newer release and downloads it if you choose to update.
- Every morning Karvo downloads its news (`karvo.rxsas.it/announcements.json`), a public file the same for everyone, and the drawings that go with it (`karvo.rxsas.it/kevin/`), to show announcements. It sends nothing about you or your data.
  No lesson data is sent; GitHub sees the request like any visit to its website, under the
  [GitHub privacy statement](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement).

## Linking a PC

If you link a PC (Settings → Linked PCs, then karvo.rxsas.it on the PC), your lessons, events, rates and settings are sent
between your phone and that PC while they are connected. Everything is **end-to-end encrypted** with a key shared only
by scanning the QR code: it travels through a relay we run on Cloudflare (`link.rxsas.it`), which forwards the encrypted
data without being able to read it and stores none of it. We count the links: for each one the server keeps a random identifier,
when a phone last used it, and whether that phone is an iPhone or Android, until the link is removed. Cloudflare sees connection details such as IP addresses, under
the [Cloudflare privacy policy](https://www.cloudflare.com/privacypolicy/). The PC keeps a read-only copy of them (from an
iPhone also athletes with their notes, sessions and race results) in its browser until you unlink it or clear the browser's data. Linking is optional; remove a PC at any time in
Settings → Linked PCs.

## Online backup (iPhone)

The online backup is optional and off until you turn it on in Settings → Backup. While it's on, Karvo sends a copy of
your data (lessons, rates, events, settings, and athletes with their notes, sessions and race results; not videos or
original PDFs) to `link.rxsas.it`, on Cloudflare, after you change something. The copy is **encrypted on your iPhone
before it leaves**. The key is kept on your iPhone, and is locked with a passkey in your iPhone's passwords or with a spare
code you keep: **we can't read your data, and we can't recover it** if you lose both.

The server stores the last 2 encrypted copies, their size and time, the locked key, a random number for the phone that
saves, and a hash of the access token. We count the backups, by when each was last updated. There are no names, emails or accounts. To limit abuse it keeps a hash of your IP
address for 24 hours when a new backup is made. *Turn off and delete* deletes everything at once; a backup not updated for
24 months is deleted by itself. Cloudflare sees connection details such as IP addresses.

## Usage statistics (iPhone)

To see how many people use Karvo and which features matter, the iPhone app sends this to `link.rxsas.it`, on Cloudflare, at
most once a week. It starts only after you tap *Accept* on the screen that explains it:

- a random number, made on your iPhone only for this, so that the same iPhone isn't counted twice;
- the Karvo version, language and theme;
- whether Athletes, the online backup and a linked PC are on or off;
- a rough number of lessons: 0, 1–10, 11–50 or more than 50.

It never sends names, lessons, notes, rates or earnings. The server keeps only the latest entry of each iPhone, with its
date, and deletes it once that iPhone has sent nothing for 90 days. To limit abuse it keeps a hash of your IP address for
24 hours, apart from the entry. Only we see the statistics; we don't sell or share them, or use them for ads. You can
turn them off at any time in Settings → Usage statistics: Karvo stops sending them and has this iPhone's entry deleted from the
server (if you are offline, the next time Karvo is opened with a connection).
Cloudflare sees connection details such as IP addresses.

## Your data, your control

Unless you link a PC, turn on the online backup or send a report, what you enter never leaves your phone, so we can't see, share, sell or delete it for you. You can export it as CSV,
delete single lessons and moments in the app, or remove everything by uninstalling Karvo (moments in your gallery stay
until you delete them there). The student names you enter are your responsibility. The same goes for your athletes' names,
birth years and videos, which are often about children: keep and share them only as your club or the parents allow.

Karvo is meant for adult ski instructors and coaches and is not directed at children.

## Changes and contact

If this policy changes, the new version will be published here with a new date.
Questions: **andreafaveri@rxsas.it**

---

# Informativa sulla privacy di Karvo

*Ultimo aggiornamento: 27 dicembre 2026 (statistiche d'uso su iPhone)* · [English](#karvo-privacy-policy)

Karvo è un'app per maestri di sci che registra le ore di lezione. È sviluppata da RexSAS. Karvo **non ha account
né pubblicità**. Tutto ciò che inserisci resta sul tuo telefono, a meno che tu non scelga di collegare un
PC (vedi *Collegare un PC*) o, su iPhone, di attivare il backup online (vedi *Backup online*). Su iPhone, dopo che hai accettato, Karvo ci invia
statistiche d'uso sulle sue impostazioni, mai ciò che inserisci (vedi *Statistiche d'uso*). L'app Android non ne invia.

## Cosa salva Karvo, e dove

- **Lezioni**: nomi degli allievi, date, durate, note, le tue tariffe orarie, i mesi pagati e le impostazioni. Restano
  solo dentro l'app sul tuo telefono. Noi non le riceviamo mai.
- **Momenti**: le foto e i video scattati con la fotocamera di Karvo vengono salvati nella galleria del telefono,
  nell'album *Karvo*. Da lì sono trattati come qualsiasi altra foto, compreso il backup cloud della galleria se l'hai
  attivato.
- **Atleti** (solo se lo attivi nelle Impostazioni): nomi, anni di nascita, gruppi e note dei tuoi atleti, gli
  allenamenti con le presenze e i risultati delle gare. Restano solo dentro l'app sul tuo telefono. I video dei tuoi
  atleti vengono salvati nella galleria del telefono, in *Movies/Karvo Athletes*, una cartella per atleta. Il PDF delle
  classifiche o le foto del foglio che importi restano dentro l'app insieme alla gara.
- **Backup**: Karvo conserva i backup automatici e manuali nella memoria privata dell'app sul tuo telefono.
- **File CSV e momenti condivisi**: quando esporti un CSV o condividi un momento, va solo dove scegli di salvarlo o
  inviarlo.
- **Backup di Android**: se il backup di Android è attivo sul tuo telefono, Android può includere i dati di Karvo nel
  backup del tuo account Google, per ripristinarli su un nuovo telefono. Quel backup è gestito da Google con il tuo
  account; noi non possiamo accedervi. Puoi disattivarlo dalle impostazioni del telefono.

## Autorizzazioni

- **Fotocamera e microfono**: solo per scattare i momenti, i video degli atleti e le foto delle classifiche, e solo
  mentre la fotocamera di Karvo è aperta. L'audio viene registrato
  solo nei video; se rifiuti il microfono, i video sono muti.
- **Sblocco con impronta o volto**: gestito interamente da Android. Karvo sa solo se lo sblocco è riuscito e non vede
  mai i dati della tua impronta o del tuo volto.
- **Memoria** (Android 9 e precedenti): solo per salvare i momenti nella galleria.

## Internet

- Entrambe le versioni Android usano internet solo per il collegamento facoltativo a un PC descritto sotto, per **Segnala un problema**
  quando premi Invia e per quanto elencato qui. L'app per iPhone lo usa anche per il backup online e le statistiche d'uso descritti sotto.
- **Segnala un problema** (Impostazioni) invia il titolo e il testo che scrivi, la versione di Karvo e il modello del telefono
  (o il browser su karvo.rxsas.it) tramite `link.rxsas.it` a GitHub, dove diventa una **segnalazione pubblica** su
  github.com/RexSAS/Karvo. Le lezioni non vengono inviate. Per limitare lo spam, il relay conserva un hash del tuo indirizzo IP per 24 ore.
  "Manda per email" apre la tua app di posta e da solo non invia nulla. **Le mie segnalazioni** ricorda i numeri delle
  segnalazioni che hai inviato (solo sul tuo dispositivo) e legge stato e risposte da GitHub tramite `link.rxsas.it`, anche quando apri Karvo, per avvisarti di una nuova risposta; viene inviato solo il numero della segnalazione. Su Android puoi **rispondere** alle tue
  segnalazioni aperte: la risposta fa la stessa strada ed è anch'essa pubblica. Una chiave casuale, tenuta sul telefono
  (il relay ne conserva solo l'hash), fa sì che solo tu possa rispondere alle tue segnalazioni. Per far cancellare una
  segnalazione (e le sue risposte), scrivi all'indirizzo in *Modifiche e contatti* con il suo numero o titolo, e
  cancelliamo la segnalazione su GitHub.
- **La lettura delle classifiche dalle foto** avviene sul telefono, con il riconoscimento del testo ML Kit di Google:
  le foto e il testo letto non vengono mai inviati. Come tutte le librerie ML Kit, invia a Google informazioni
  diagnostiche e di utilizzo su sé stessa (per esempio il modello del telefono, la versione di Android e quanto è durata
  una lettura), come descritto nella [dichiarazione sui dati di ML Kit](https://developers.google.com/ml-kit/android-data-disclosure).
  I PDF delle classifiche li legge Karvo da sola, offline.
- La **versione GitHub** controlla su GitHub (`api.github.com`) se c'è una nuova versione e la scarica se scegli di
  aggiornare. Non viene inviato alcun dato delle lezioni; GitHub vede la richiesta come qualsiasi visita al suo sito,
  secondo la sua [informativa sulla privacy](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement).
- Ogni mattina Karvo scarica le sue novità (`karvo.rxsas.it/announcements.json`), un file pubblico uguale per tutti, e i disegni che lo accompagnano (`karvo.rxsas.it/kevin/`), per mostrare gli annunci. Non invia nulla su di te o sui tuoi dati.

## Collegare un PC

Se colleghi un PC (Impostazioni → PC collegati, poi karvo.rxsas.it sul PC), le tue lezioni, gli eventi, le tariffe e le impostazioni
vengono inviate tra il telefono e quel PC mentre sono connessi. Tutto è **cifrato end-to-end** con una chiave condivisa
solo scansionando il codice QR: passa attraverso un relay che gestiamo su Cloudflare (`link.rxsas.it`), che inoltra i
dati cifrati senza poterli leggere e non ne conserva nessuno. Contiamo i collegamenti: per ognuno il server conserva un
identificativo casuale, quando un telefono l'ha usato l'ultima volta e se è un iPhone o Android, finché il collegamento non viene rimosso. Cloudflare vede i dati di connessione, come gli indirizzi
IP, secondo la sua [informativa sulla privacy](https://www.cloudflare.com/privacypolicy/). Il PC ne conserva una copia di
sola lettura (da un iPhone anche atleti con le note, allenamenti e risultati delle gare) nel browser finché non lo scolleghi o non cancelli i dati del browser. Il collegamento è
facoltativo; puoi rimuovere un PC in qualsiasi momento da Impostazioni → PC collegati.

## Backup online (iPhone)

Il backup online è facoltativo e spento finché non lo attivi in Impostazioni → Backup. Quando è attivo, dopo ogni modifica
Karvo invia una copia dei tuoi dati (lezioni, tariffe, eventi, impostazioni, e atleti con note, allenamenti e risultati
delle gare; non i video né i PDF originali) a `link.rxsas.it`, su Cloudflare. La copia è **cifrata sul tuo iPhone prima di
partire**. La chiave resta sul tuo iPhone ed è protetta da una passkey tra le password dell'iPhone o da un codice di riserva
che conservi tu: **noi non possiamo leggere i tuoi dati, né recuperarli** se perdi entrambi.

Il server conserva le ultime 2 copie cifrate, la loro dimensione e data, la chiave protetta, un numero casuale per il
telefono che salva e un hash del codice di accesso. Contiamo i backup, in base all'ultimo aggiornamento di ognuno. Nessun nome, email o account. Per limitare gli abusi, quando si crea un
nuovo backup conserva per 24 ore un hash del tuo indirizzo IP. *Spegni ed elimina* cancella tutto subito; un backup non
aggiornato per 24 mesi viene cancellato da solo. Cloudflare vede i dati di connessione, come gli indirizzi IP.

## Statistiche d'uso (iPhone)

Per sapere quante persone usano Karvo e quali funzioni contano, l'app per iPhone invia questo a `link.rxsas.it`, su Cloudflare,
al massimo una volta a settimana. Inizia solo dopo che tocchi *Accetto* nella schermata che lo spiega:

- un numero casuale, creato sul tuo iPhone solo per questo, per non contare due volte lo stesso iPhone;
- la versione di Karvo, la lingua e il tema;
- se Atleti, il backup online e un PC collegato sono attivi o no;
- un numero indicativo di lezioni: 0, 1–10, 11–50 o più di 50.

Non invia mai nomi, lezioni, note, tariffe o guadagni. Il server conserva solo l'ultimo invio di ogni iPhone, con la data, e lo
cancella quando quell'iPhone non invia nulla per 90 giorni. Per limitare gli abusi conserva per 24 ore un hash del tuo indirizzo
IP, separato dall'invio. Le statistiche le vediamo solo noi: non le vendiamo, non le condividiamo e non le usiamo per la
pubblicità. Puoi disattivarle in qualsiasi momento in Impostazioni → Statistiche d'uso: Karvo smette di inviarle e fa cancellare
dal server i dati di questo iPhone (se sei offline, alla prossima apertura di Karvo con una connessione). Cloudflare vede i dati di connessione, come gli indirizzi IP.

## I tuoi dati, sotto il tuo controllo

Se non colleghi un PC, non attivi il backup online e non invii segnalazioni, ciò che inserisci non lascia mai il telefono, quindi non possiamo vederlo, condividerlo, venderlo né cancellarlo per te.
Puoi esportare i tuoi dati in CSV, eliminare singole lezioni e momenti nell'app, oppure rimuovere tutto disinstallando Karvo (i
momenti nella galleria restano finché non li elimini da lì). I nomi degli allievi che inserisci sono sotto la tua
responsabilità. Lo stesso vale per nomi, anni di nascita e video dei tuoi atleti, spesso
bambini: conservali e condividili solo come consentono la tua società e i genitori.

Karvo è pensata per maestri di sci e allenatori adulti e non è rivolta ai bambini.

## Modifiche e contatti

Se questa informativa cambia, la nuova versione sarà pubblicata qui con una nuova data.
Domande: **andreafaveri@rxsas.it**
