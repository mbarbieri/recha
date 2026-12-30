package app.recha.lesson

import app.recha.exercise.Exercise
import app.recha.exercise.Exercise.*
import app.recha.text.Words
import app.recha.text.en

/**
 * Un fatto curioso sulla musica, uno al giorno alla fine della prima lezione. Accanto a ognuno, la pagina di en.wikipedia.org con cui è stato verificato.
 * I nomi delle costanti sono salvati nei progressi: non vanno cambiati.
 *
 * @param exercises dopo quali esercizi ha più senso.
 */
enum class Curiosity(private val words: Words, vararg val exercises: Exercise) {
    /** Snowball_(cockatoo) */
    SNOWBALL(
        "Snowball, un cacatua, balla a tempo con i Backstreet Boys. Se la canzone rallenta o accelera, cerca di seguirla." en
            "Snowball the cockatoo dances in time to the Backstreet Boys. When the song slows down or speeds up, he tries to follow it.",
        TAP, ON_BEAT,
    ),
    /** Tristan_und_Isolde */
    TRISTAN(
        "Il primo accordo di «Tristano e Isotta» di Wagner resta sospeso per ore: la tensione si scioglie solo alla fine dell’opera." en
            "The first chord of Wagner’s “Tristan und Isolde” is left hanging for hours: the tension only resolves at the very end of the opera.",
        RESOLVED, PULL,
    ),
    /** Ut_queant_laxis */
    UT_RE_MI(
        "Ut, re, mi, fa, sol, la vengono da un inno medievale: ogni frase comincia un grado più in alto, e la sua prima sillaba dà il nome alla nota." en
            "Do, re, mi began as ut, re, mi in a medieval hymn: each phrase starts one step higher, and its first syllable names the note.",
        DEGREES, SCALE_DEGREES, MISSING, NUMBER,
    ),
    /** Ah!_vous_dirai-je,_maman */
    TWINKLE(
        "«Brilla brilla la stellina» sale subito di una quinta. Su questa melodia francese Mozart scrisse dodici variazioni." en
            "“Twinkle, Twinkle, Little Star” goes straight up a fifth. Mozart wrote twelve variations on this French tune.",
        INTERVALS_UP, FIND_INTERVAL,
    ),
    /** Over_the_Rainbow */
    RAINBOW(
        "«Over the Rainbow» comincia con un salto di ottava. I produttori volevano toglierla dal «Mago di Oz»: secondo loro rallentava il film." en
            "“Over the Rainbow” opens with an octave leap. The producers wanted it out of “The Wizard of Oz”: they thought it slowed the film down.",
        INTERVALS_UP, WIDER,
    ),
    /** Tritone */
    TRITONE(
        "Si racconta che nel Medioevo la Chiesa vietasse il tritono, «il diavolo in musica». Non c’è nessuna prova che l’abbia fatto." en
            "People say the medieval Church banned the tritone, “the devil in music”. There’s no evidence that it ever did.",
        INTERVALS_TOGETHER,
    ),
    /** Symphony_No._1_(Mahler) */
    MAHLER(
        "Nella sua Prima sinfonia Mahler mette «Fra Martino» in minore: comincia un contrabbasso solo, e la filastrocca diventa una marcia funebre." en
            "In his First Symphony Mahler puts “Frère Jacques” in minor: a solo double bass starts it, and the nursery rhyme becomes a funeral march.",
        MODE, MINOR_DEGREES, MINOR_MELODY,
    ),
    /** Boléro */
    BOLERO(
        "Nel «Boléro» di Ravel il rullante ripete lo stesso ritmo 169 volte." en
            "In Ravel’s “Boléro” the snare drum repeats the same rhythm 169 times.",
        TAP_RHYTHM, RHYTHM, COMPOSE,
    ),
    /** With_or_Without_You */
    WITH_OR_WITHOUT_YOU(
        "«With or Without You» degli U2 ripete lo stesso giro dall’inizio alla fine: I, V, vi, IV." en
            "U2’s “With or Without You” repeats the same loop from start to finish: I, V, vi, IV.",
        PROGRESSION, LOOP,
    ),
    /** W._C._Handy */
    TUTWILER(
        "Verso il 1903, in una stazione del Mississippi, W. C. Handy sentì un uomo suonare la chitarra con un coltello premuto sulle corde. Anni dopo ne ricavò «Yellow Dog Blues»." en
            "Around 1903, at a train station in Mississippi, W. C. Handy heard a man playing guitar with a knife pressed on the strings. Years later he turned it into “Yellow Dog Blues”.",
        BLUES_CHORDS, MAJOR_NOTE,
    ),
    /** We_Will_Rock_You */
    ROCK_YOU(
        "«We Will Rock You» dei Queen è fatta quasi solo di piedi e mani: l’assolo di chitarra arriva negli ultimi trenta secondi." en
            "Queen’s “We Will Rock You” is almost all stomps and claps: the guitar solo only arrives in the last thirty seconds.",
        TAP, ON_BEAT, TAP_RHYTHM,
    ),
    /** Stayin'_Alive */
    STAYIN_ALIVE(
        "«Stayin’ Alive» va a circa 103 battiti al minuto, il ritmo giusto per il massaggio cardiaco. Per questo si usa nei corsi di primo soccorso." en
            "“Stayin’ Alive” runs at about 103 beats per minute, the right pace for CPR. That’s why it’s used in first aid classes.",
        TAP, TAP_GROUPS,
    ),
    /** Seven_Nation_Army */
    SEVEN_NATION(
        "Il riff di «Seven Nation Army» dei White Stripes sembra un basso, ma è una chitarra con un pedale che la abbassa di un’ottava." en
            "The riff in “Seven Nation Army” by the White Stripes sounds like a bass, but it’s a guitar with a pedal that drops it an octave.",
        INTERVALS_DOWN, NUMBER, HOME_OR_NOT,
    ),
    /** Smoke_on_the_Water */
    SMOKE(
        "«Smoke on the Water» dei Deep Purple racconta un incendio vero, quello del casinò di Montreux. Il riff è di sole quattro note, suonate per quarte." en
            "Deep Purple’s “Smoke on the Water” is about a real fire, at the Montreux casino. The riff has just four notes, played in fourths.",
        INTERVALS_TOGETHER, PENTATONIC,
    ),
    /** (I_Can't_Get_No)_Satisfaction */
    SATISFACTION(
        "Keith Richards raccontava di aver registrato il riff di «Satisfaction» nel sonno: sul nastro c’erano due minuti di chitarra e poi quaranta di lui che russava." en
            "Keith Richards said he recorded the “Satisfaction” riff in his sleep: the tape had two minutes of guitar, then forty of him snoring.",
        MEMORY, LICK,
    ),
    /** Black_Sabbath_(song) */
    BLACK_SABBATH(
        "Il riff di «Black Sabbath» si regge su un tritono. L’idea venne quando il bassista si mise a suonare «Marte» dai «Pianeti» di Holst." en
            "The “Black Sabbath” riff is built on a tritone. The idea came when the bass player started playing “Mars” from Holst’s “The Planets”.",
        INTERVALS_TOGETHER, POWER_CHORDS,
    ),
    /** Purple_Haze */
    PURPLE_HAZE(
        "In «Purple Haze» c’è un accordo di settima con la nona aumentata. I chitarristi lo chiamano «accordo di Hendrix»." en
            "“Purple Haze” uses a seventh chord with a sharp ninth. Guitarists call it the “Hendrix chord”.",
        CHORD_TYPES, BLUES_SEVENTH,
    ),
    /** Yesterday_(song) */
    YESTERDAY(
        "Paul McCartney sognò la melodia di «Yesterday». In attesa delle parole giuste la cantava come «Scrambled Eggs», uova strapazzate." en
            "Paul McCartney dreamed the tune of “Yesterday”. Until he found the right words he sang it as “Scrambled Eggs”.",
        MELODY, REBUILD,
    ),
    /** Hey_Jude */
    HEY_JUDE(
        "In «Hey Jude» dei Beatles il «na na na» finale dura più di quattro minuti: più di tutto quello che viene prima." en
            "In the Beatles’ “Hey Jude” the final “na na na” lasts over four minutes: longer than everything before it.",
        SCALE_MELODY, FLAT_SEVEN_CHORD,
    ),
    /** Sweet_Child_o'_Mine */
    SWEET_CHILD(
        "Il riff di «Sweet Child o’ Mine» dei Guns N’ Roses nacque come riscaldamento: Slash lo suonava facendo le smorfie al batterista." en
            "The riff in “Sweet Child o’ Mine” by Guns N’ Roses began as a warm-up: Slash played it while making faces at the drummer.",
        LICK, DEGREE_MELODY, FIND_NOTE,
    ),
    /** Stairway_to_Heaven */
    STAIRWAY(
        "«Stairway to Heaven» dei Led Zeppelin comincia con un basso che scende di mezzo tono alla volta. La batteria entra solo dopo più di quattro minuti." en
            "Led Zeppelin’s “Stairway to Heaven” starts with a bass line going down in half steps. The drums only come in after more than four minutes.",
        BASS_VOICE, CHROMATIC,
    ),
    /** While_My_Guitar_Gently_Weeps */
    GENTLY_WEEPS(
        "In «While My Guitar Gently Weeps» dei Beatles la chitarra solista è di Eric Clapton, ma il disco non lo diceva." en
            "The lead guitar on the Beatles’ “While My Guitar Gently Weeps” is Eric Clapton, but the record didn’t credit him.",
        BENDING, WRITE_GUITAR_LOOP,
    ),
    /** Ice_Ice_Baby */
    UNDER_PRESSURE(
        "Il giro di basso di «Ice Ice Baby» è quello di «Under Pressure» dei Queen e David Bowie, che furono riconosciuti come autori solo dopo il successo." en
            "The bass line of “Ice Ice Baby” is the one from “Under Pressure” by Queen and David Bowie, who were only credited after it became a hit.",
        BASS_LINE, CHANGED,
    ),
    /** Louie_Louie */
    LOUIE_LOUIE(
        "L’FBI studiò per 31 mesi le parole di «Louie Louie», cercando oscenità. Concluse che non si capiva niente." en
            "The FBI studied the words of “Louie Louie” for 31 months, looking for obscenities. It concluded that they couldn’t be made out.",
        CHORDS,
    ),
    /** Twist_and_Shout */
    TWIST_AND_SHOUT(
        "«Twist and Shout» dei Beatles è il primo tentativo. Ne provarono un secondo, ma John Lennon non aveva più voce." en
            "The Beatles’ “Twist and Shout” is the first take. They tried a second one, but John Lennon had no voice left.",
        CHORDS, BASS_LINE,
    ),
    /** Johnny_B._Goode */
    VOYAGER(
        "«Johnny B. Goode» di Chuck Berry viaggia nello spazio dal 1977, su un disco dorato a bordo delle due sonde Voyager." en
            "Chuck Berry’s “Johnny B. Goode” has been traveling through space since 1977, on a golden record aboard the two Voyager probes.",
        TWELVE_BARS,
    ),
    /** Robert_Johnson */
    ROBERT_JOHNSON(
        "Robert Johnson, leggenda del blues, registrò in tutto 29 canzoni in due sole occasioni, nel 1936 e nel 1937." en
            "Blues legend Robert Johnson recorded just 29 songs, on two occasions, in 1936 and 1937.",
        BLUES_CHORDS, BLUES_SCALES,
    ),
    /** B.B._King */
    LUCILLE(
        "B.B. King chiamava Lucille le sue chitarre: era il nome della donna per cui due uomini si erano azzuffati a un suo concerto, dando fuoco al locale." en
            "B.B. King named his guitars Lucille, after the woman two men had fought over at one of his shows, setting the place on fire.",
        BENDING, MAJOR_LICK,
    ),
    /** Layla */
    LAYLA(
        "Eric Clapton aveva scritto «Layla» come una ballata lenta. Diventò rock con il riff che, racconta lui, inventò Duane Allman." en
            "Eric Clapton wrote “Layla” as a ballad. It turned into rock with the riff that, he says, Duane Allman came up with.",
        LICK, MAJOR_LICK,
    ),
    /** Bohemian_Rhapsody */
    BOHEMIAN(
        "«Bohemian Rhapsody» dei Queen non ha un ritornello, e in alcune parti ci sono 180 registrazioni una sopra l’altra." en
            "Queen’s “Bohemian Rhapsody” has no chorus, and in some sections there are 180 recordings layered on top of each other.",
        TOP_VOICE, KEY_CHANGE,
    ),
    /** Livin'_on_a_Prayer */
    PRAYER(
        "Nell’ultimo ritornello di «Livin’ on a Prayer» dei Bon Jovi la tonalità sale di una terza minore." en
            "In the last chorus of Bon Jovi’s “Livin’ on a Prayer” the key goes up a minor third.",
        KEY_CHANGE, NEW_KEY,
    ),
    /** Penny_Lane */
    PENNY_LANE(
        "«Penny Lane» dei Beatles cambia tonalità di continuo: la strofa è in si, il ritornello un tono sotto." en
            "The Beatles’ “Penny Lane” keeps changing key: the verse is in B, the chorus a whole step lower.",
        NEW_KEY, KEY_CHANGE,
    ),
    /** Stand_by_Me_(Ben_E._King_song) */
    STAND_BY_ME(
        "Il giro di «Stand by Me» è I, vi, IV, V: piaceva tanto negli anni Cinquanta che in inglese si chiama «’50s progression»." en
            "The loop in “Stand by Me” is I, vi, IV, V: so popular in its day that it’s called the ’50s progression.",
        LOOP, COLOR_CHORDS, LOOP_START,
    ),
    /** Creep_(Radiohead_song) */
    CREEP(
        "«Creep» dei Radiohead ripete quattro accordi: I, III, IV e iv. Somiglia a «The Air That I Breathe», e gli autori di quella canzone ora firmano anche questa." en
            "Radiohead’s “Creep” repeats four chords: I, III, IV and iv. It’s close to “The Air That I Breathe”, whose writers are now credited on it too.",
        MINOR_OR_DOMINANT, THIRD_CHORD, COMPLETE,
    ),
    /** Eleanor_Rigby */
    RIGBY(
        "In «Eleanor Rigby» nessuno dei Beatles suona uno strumento: ci sono otto archi. La melodia della strofa è nel modo dorico." en
            "No Beatle plays an instrument on “Eleanor Rigby”: there are eight strings. The verse melody is in the Dorian mode.",
        MODE_COLOR, MODE_NOTE, MINOR_DEGREES,
    ),
    /** Theme_from_Mission:_Impossible */
    MISSION(
        "Il ritmo di «Mission: Impossible» è due note lunghe e due corte. In codice Morse sono M e I, le iniziali del titolo; nessuno sa se fosse voluto." en
            "The rhythm of “Mission: Impossible” is two long notes and two short ones. In Morse code that’s M and I, its initials; nobody knows if it was on purpose.",
        LENGTH, SPLIT,
    ),
    /** Golden_Brown */
    GOLDEN_BROWN(
        "«Golden Brown» degli Stranglers sembra un valzer, ma nelle parti strumentali c’è un battito in più: tredici invece di dodici." en
            "“Golden Brown” by the Stranglers feels like a waltz, but the instrumental parts have an extra beat: thirteen instead of twelve.",
        BUILD_METERS, METER,
    ),
    /** The_House_of_the_Rising_Sun */
    RISING_SUN(
        "Gli Animals registrarono «The House of the Rising Sun» al primo colpo: una sola esecuzione, il 18 maggio 1964." en
            "The Animals recorded “The House of the Rising Sun” in a single take, on May 18, 1964.",
        TAP_METERS, COMPOUND, GUITAR_CHORD,
    ),
    /** Nothing_Else_Matters */
    NOTHING_ELSE(
        "L’inizio di «Nothing Else Matters» dei Metallica sono quattro corde a vuoto: James Hetfield lo trovò mentre parlava al telefono con la fidanzata." en
            "Metallica’s “Nothing Else Matters” opens on four open strings: James Hetfield came up with it while on the phone with his girlfriend.",
        GUITAR_CHORD, FIND_NOTE,
    ),
    /** Kashmir_(song) */
    KASHMIR(
        "In «Kashmir» dei Led Zeppelin la chitarra conta per tre e la voce per quattro." en
            "In Led Zeppelin’s “Kashmir” the guitar counts in three and the voice in four.",
        COMPOUND, BUILD_METERS, METER,
    ),
    /** Start_Me_Up */
    START_ME_UP(
        "«Start Me Up» dei Rolling Stones era nata come un reggae. La versione rock restò in archivio per tre anni, fino al 1981." en
            "“Start Me Up” by the Rolling Stones started out as a reggae song. The rock version sat in the vaults for three years, until 1981.",
        OFFBEAT, WRITE_GUITAR_LOOP,
    ),
    /** You_Really_Got_Me */
    KINKS(
        "Per il suono graffiante di «You Really Got Me», Dave Davies dei Kinks tagliò con una lametta il cono del suo amplificatore." en
            "To get the raw sound of “You Really Got Me”, Dave Davies of the Kinks slashed his amp’s speaker cone with a razor blade.",
        BLUES_SEVENTH, POWER_CHORDS,
    ),
    /** Power_chord */
    POWER_CHORD(
        "I power chord del rock non sono né maggiori né minori: hanno solo fondamentale e quinta, e manca proprio la terza." en
            "Rock’s power chords are neither major nor minor: they only have a root and a fifth, and the third is missing.",
        CHORD_QUALITY, POWER_CHORDS,
    ),
    /** A_Hard_Day's_Night_(song) */
    HARD_DAY(
        "L’accordo che apre «A Hard Day’s Night» dei Beatles fa discutere ancora: chitarra, basso e pianoforte suonano insieme note diverse, e ognuno gli dà un nome." en
            "The opening chord of the Beatles’ “A Hard Day’s Night” is still debated: guitar, bass and piano play different notes at once, and everyone names it differently.",
        CHORD_TYPES, INVERSIONS,
    ),
    /** Tomorrow_Never_Knows */
    TOMORROW(
        "«Tomorrow Never Knows» dei Beatles resta quasi sempre sullo stesso accordo, sopra una nota di fondo: un do tenuto da una tambura indiana." en
            "The Beatles’ “Tomorrow Never Knows” stays almost entirely on one chord, over a drone: a C held by an Indian tambura.",
        FIND_HOME, HOME_OR_NOT,
    ),
    /** A_Day_in_the_Life */
    DAY_IN_THE_LIFE(
        "L’ultimo accordo di «A Day in the Life» dei Beatles dura più di quaranta secondi: mentre si spegneva, i tecnici alzavano il volume." en
            "The last chord of the Beatles’ “A Day in the Life” rings for over forty seconds: as it faded, the engineers turned up the volume.",
        RESOLVED, LENGTH,
    ),
    /** Sunshine_of_Your_Love */
    SUNSHINE(
        "Nel riff di «Sunshine of Your Love» dei Cream c’è la blue note. Secondo Clapton, il bassista Jack Bruce lo inventò dopo un concerto di Hendrix." en
            "The riff in Cream’s “Sunshine of Your Love” has the blue note in it. According to Clapton, bass player Jack Bruce wrote it after a Hendrix concert.",
        BLUE_NOTE, BLUES_SCALES,
    ),
    /** My_Generation */
    MY_GENERATION(
        "In «My Generation» degli Who c’è uno dei primi assoli di basso della storia del rock." en
            "“My Generation” by the Who has one of the first bass solos in rock history.",
        BASS_VOICE,
    ),
    /** Walk_on_the_Wild_Side_(Lou_Reed_song) */
    WILD_SIDE(
        "In «Walk on the Wild Side» di Lou Reed i bassi sono due, un contrabbasso e un basso elettrico. Li suona Herbie Flowers, che così fu pagato due volte." en
            "Lou Reed’s “Walk on the Wild Side” has two basses, a double bass and an electric one. Herbie Flowers played both, so he got paid twice.",
        BASS_LINE, INVERSIONS,
    ),
    /** When_the_Levee_Breaks */
    LEVEE(
        "La batteria di «When the Levee Breaks» dei Led Zeppelin fu registrata nell’ingresso di una vecchia casa di campagna, con i microfoni appesi sopra le scale." en
            "The drums on Led Zeppelin’s “When the Levee Breaks” were recorded in the hall of an old country house, with the microphones hung over the stairs.",
        RHYTHM, ON_BEAT, GROUPS,
    ),
    /** Don't_Stop_Believin' */
    JOURNEY(
        "In «Don’t Stop Believin’» dei Journey il vero ritornello arriva quando mancano solo cinquanta secondi alla fine." en
            "In Journey’s “Don’t Stop Believin’” the real chorus only arrives with fifty seconds left.",
        SHAPE, CHANGED_BAR,
    ),
    /** Black_Dog_(Led_Zeppelin_song) */
    BLACK_DOG(
        "«Black Dog» dei Led Zeppelin prende il nome da un labrador nero che girava intorno allo studio." en
            "Led Zeppelin’s “Black Dog” is named after a black Labrador that wandered around the studio.",
        SYNCOPATIONS, BUILD_SYNCOPATION,
    ),
    /** Jaws_(soundtrack) */
    JAWS(
        "Quando John Williams gli suonò le due note dello «Squalo», Steven Spielberg si mise a ridere: pensava che fosse uno scherzo." en
            "When John Williams played him the two notes of “Jaws”, Steven Spielberg laughed: he thought it was a joke.",
        SAME, INTERVALS_UP,
    ),
    /** NBC_chimes */
    NBC(
        "Nel 1950 le tre note della radio NBC furono il primo marchio americano fatto solo di suoni. Cominciano con una sesta maggiore." en
            "In 1950 the three notes of the NBC network became the first US trademark made only of sound. They start with a major sixth.",
        INTERVALS_IN_KEY, INTERVALS_UP,
    ),
    /** Pachelbel's_Canon */
    PACHELBEL(
        "Nel «Canone» di Pachelbel il basso ripete lo stesso giro 28 volte, mentre i tre violini si rincorrono." en
            "In Pachelbel’s “Canon” the bass repeats the same pattern 28 times while the three violins chase each other.",
        LOOP_START, BASS_LINE, WRITE_LOOP,
    ),
    /** BACH_motif */
    BACH(
        "In tedesco il si bemolle si chiama B e il si naturale H. Così Bach poteva firmare la sua musica con quattro note: B, A, C, H." en
            "In German, B flat is called B and B natural is called H. So Bach could sign his music with four notes: B, A, C, H.",
        TRANSCRIBE, CHROMATIC, OUTSIDE,
    ),
    /** 4′33″ */
    CAGE(
        "In «4′33″» di John Cage i musicisti non suonano niente per quattro minuti e trentatré secondi." en
            "In John Cage’s “4′33″” the musicians play nothing for four minutes and thirty-three seconds.",
        RESTS,
    ),
    /** Symphony_No._5_(Beethoven) */
    VICTORY(
        "Tre note brevi e una lunga: l’inizio della Quinta di Beethoven, in Morse, è una V. In guerra la BBC lo trasmetteva come segnale di vittoria." en
            "Three short notes and a long one: in Morse code the opening of Beethoven’s Fifth is a V. During the war the BBC broadcast it as a sign of victory.",
        INTERVALS_DOWN, LENGTH,
    ),
    /** The_Entertainer_(rag) */
    STING(
        "«The Entertainer» di Scott Joplin è del 1902. Tornò in classifica più di settant’anni dopo, grazie al film «La stangata»." en
            "Scott Joplin wrote “The Entertainer” in 1902. It was back in the charts over seventy years later, thanks to the film “The Sting”.",
        SYNCOPATIONS, OFFBEAT,
    ),
    /** Can't_Help_Falling_in_Love */
    ELVIS(
        "La melodia di «Can’t Help Falling in Love» di Elvis Presley viene da una canzone francese del 1784, «Plaisir d’amour»." en
            "The tune of Elvis Presley’s “Can’t Help Falling in Love” comes from a French song of 1784, “Plaisir d’amour”.",
        DEGREE_MELODY, SCALE_MELODY,
    ),
    /** My_Sweet_Lord */
    SWEET_LORD(
        "Nel 1976 un giudice stabilì che George Harrison, scrivendo «My Sweet Lord», aveva copiato «He’s So Fine» senza accorgersene." en
            "In 1976 a judge ruled that George Harrison, writing “My Sweet Lord”, had copied “He’s So Fine” without realizing it.",
        MELODY, CHANGED,
    ),
    /** So_What_(Miles_Davis_composition) */
    SO_WHAT(
        "«So What» di Miles Davis usa solo il modo dorico: prima sul re, poi mezzo tono sopra, poi di nuovo sul re." en
            "Miles Davis’s “So What” uses only the Dorian mode: first on D, then a half step up, then back on D.",
        MODES, MODE_COLOR, ALL_MODES,
    ),
    /** Take_Five */
    TAKE_FIVE(
        "«Take Five» è in 5/4 perché il batterista del quartetto di Dave Brubeck voleva un brano con quel tempo." en
            "“Take Five” is in 5/4 because the drummer in Dave Brubeck’s quartet wanted a piece in that meter.",
        BUILD_METERS, METER,
    ),
    /** Good_Vibrations */
    GOOD_VIBRATIONS(
        "Per i tre minuti e mezzo di «Good Vibrations» i Beach Boys consumarono più di novanta ore di nastro." en
            "The Beach Boys used over ninety hours of tape to make the three and a half minutes of “Good Vibrations”.",
        TOP_VOICE, STEP, DIRECTION,
    ),
    /** Paranoid_(Black_Sabbath_song) */
    PARANOID(
        "«Paranoid» dei Black Sabbath fu scritta all’ultimo, per riempire tre minuti che mancavano all’album." en
            "Black Sabbath’s “Paranoid” was a last-minute addition, written to fill three minutes missing from the album.",
        PENTATONIC, POWER_CHORDS,
    ),
    /** Money_(Pink_Floyd_song) */
    MONEY(
        "«Money» dei Pink Floyd è in gran parte in 7/4. Per l’assolo di chitarra passa al 4/4." en
            "Pink Floyd’s “Money” is mostly in 7/4. For the guitar solo it switches to 4/4.",
        METER, BUILD_METERS,
    ),
    /** Norwegian_Wood_(This_Bird_Has_Flown) */
    NORWEGIAN(
        "«Norwegian Wood» dei Beatles fu il primo disco rock occidentale con un sitar. Lo suona George Harrison." en
            "The Beatles’ “Norwegian Wood” was the first Western rock recording with a sitar. George Harrison plays it.",
        MODE_PHRASE, MODES,
    ),
    ;

    val text get() = words.text
}
