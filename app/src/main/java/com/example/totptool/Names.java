package com.example.totptool;

import android.content.Context;
import android.content.SharedPreferences;
import java.security.SecureRandom;
import java.util.*;

/** Random full names per country and gender. A name is never given twice. */
final class Names {
    static final String[] COUNTRIES = {"Bangladesh", "India", "Pakistan", "Nepal", "USA", "UK", "Canada", "Australia"};
    static final String[] GENDERS = {"Male", "Female"};
    private static final SecureRandom RND = new SecureRandom();

    private static String[] a(String s) { return s.split(","); }

    // country -> {male first, female first, last}
    private static final Map<String, String[][]> DATA = new HashMap<>();
    static {
        DATA.put("Bangladesh", new String[][]{
            a("Rahim,Karim,Hasan,Hossain,Imran,Tanvir,Sabbir,Rakib,Arif,Shakib,Mahmud,Faisal,Nasir,Jahid,Mehedi,Rubel,Sohel,Shamim,Masud,Kamal,Zahid,Rashed,Nayeem,Tareq,Asif,Mizanur,Jubayer,Habib,Anik,Sumon"),
            a("Fatema,Ayesha,Nusrat,Sumaiya,Farzana,Rima,Jannat,Sadia,Tasnim,Mim,Shirin,Nazma,Rokeya,Afroza,Sharmin,Mitu,Popy,Laboni,Tania,Rubina,Salma,Nasrin,Mahfuza,Kulsum,Jesmin,Parvin,Shapla,Sultana,Riya,Anika"),
            a("Ahmed,Rahman,Islam,Hossain,Khan,Chowdhury,Uddin,Miah,Sarker,Akter,Begum,Talukder,Mondal,Sheikh,Biswas,Haque,Siddique,Alam,Mollah,Bhuiyan,Majumder,Sikder,Khandaker,Pramanik,Howlader")});
        DATA.put("India", new String[][]{
            a("Aarav,Vivaan,Aditya,Arjun,Rohan,Karan,Rahul,Amit,Vikram,Sanjay,Ravi,Manish,Deepak,Suresh,Nikhil,Pranav,Harsh,Kunal,Varun,Ankit,Gaurav,Siddharth,Mohit,Rajesh,Yash,Dev,Ishaan,Tarun,Naveen,Vishal"),
            a("Aanya,Diya,Ananya,Priya,Neha,Pooja,Kavya,Sneha,Riya,Isha,Meera,Anjali,Nisha,Swati,Divya,Shreya,Tanvi,Pallavi,Sakshi,Komal,Radhika,Sunita,Rekha,Anita,Kritika,Aditi,Simran,Preeti,Lavanya,Bhavna"),
            a("Sharma,Verma,Gupta,Singh,Patel,Kumar,Mehta,Joshi,Reddy,Nair,Iyer,Das,Bose,Chatterjee,Banerjee,Agarwal,Mishra,Pandey,Yadav,Shah,Desai,Kapoor,Malhotra,Chopra,Rao")});
        DATA.put("Pakistan", new String[][]{
            a("Ali,Ahmed,Usman,Bilal,Hamza,Zain,Faisal,Imran,Kamran,Salman,Shahid,Tariq,Waqar,Asad,Danish,Fahad,Junaid,Naveed,Omar,Rizwan,Saad,Talha,Umair,Yasir,Zeeshan,Adeel,Haris,Irfan,Mubashir,Noman"),
            a("Ayesha,Fatima,Zainab,Hina,Sana,Maryam,Amna,Bushra,Iqra,Khadija,Laiba,Mahnoor,Nimra,Rabia,Saima,Sidra,Uzma,Farah,Hira,Mehwish,Nida,Rubab,Samina,Tahira,Zara,Aliya,Anum,Shazia,Sumbal,Areeba"),
            a("Khan,Malik,Sheikh,Butt,Chaudhry,Qureshi,Siddiqui,Raza,Hussain,Abbasi,Mirza,Baig,Rana,Javed,Iqbal,Ansari,Bhatti,Gill,Niazi,Awan,Hashmi,Farooqi,Memon,Lodhi,Durrani")});
        DATA.put("Nepal", new String[][]{
            a("Ram,Shyam,Hari,Bishal,Suman,Prakash,Sujan,Anil,Binod,Dipak,Kiran,Manoj,Nabin,Roshan,Sandip,Bikash,Rajan,Santosh,Umesh,Yubraj,Aayush,Bibek,Kamal,Niraj,Pradip,Rabin,Sagar,Sunil,Tek,Dinesh"),
            a("Sita,Gita,Anita,Sunita,Mina,Laxmi,Sarita,Kabita,Rita,Sushma,Puja,Binita,Rekha,Samjhana,Sabina,Nisha,Manisha,Kopila,Asmita,Bimala,Deepa,Januka,Muna,Pratima,Radha,Shanti,Sristi,Trishna,Usha,Anjana"),
            a("Sharma,Adhikari,Thapa,Gurung,Rai,Tamang,Shrestha,Karki,Basnet,Poudel,Khadka,Magar,Limbu,Bhandari,Pandey,Koirala,Regmi,Acharya,Neupane,Ghimire,Dahal,Bista,Chhetri,Subedi,Joshi")});
        DATA.put("USA", new String[][]{
            a("James,John,Robert,Michael,William,David,Richard,Joseph,Thomas,Charles,Daniel,Matthew,Anthony,Mark,Steven,Andrew,Kevin,Brian,Jason,Ryan,Eric,Justin,Brandon,Tyler,Nathan,Aaron,Adam,Gregory,Patrick,Dylan"),
            a("Mary,Patricia,Jennifer,Linda,Elizabeth,Barbara,Susan,Jessica,Sarah,Karen,Nancy,Lisa,Emily,Ashley,Amanda,Megan,Rachel,Laura,Hannah,Olivia,Samantha,Nicole,Megan,Brittany,Kayla,Heather,Amber,Danielle,Rebecca,Stephanie"),
            a("Smith,Johnson,Williams,Brown,Jones,Miller,Davis,Wilson,Anderson,Taylor,Thomas,Moore,Martin,Jackson,Thompson,White,Harris,Clark,Lewis,Walker,Hall,Allen,Young,King,Wright,Scott,Green,Baker,Adams,Nelson")});
        DATA.put("UK", new String[][]{
            a("Oliver,George,Harry,Jack,Jacob,Noah,Charlie,Thomas,Oscar,William,Henry,Alfie,Freddie,Archie,Leo,Joshua,Ethan,Lewis,Callum,Connor,Liam,Rhys,Callan,Dominic,Edward,Harvey,Jamie,Lucas,Reece,Toby"),
            a("Olivia,Amelia,Isla,Ava,Emily,Sophie,Grace,Lily,Poppy,Ella,Freya,Charlotte,Isabelle,Evie,Millie,Daisy,Phoebe,Jessica,Chloe,Holly,Imogen,Megan,Lucy,Eleanor,Georgia,Hannah,Bethany,Erin,Rosie,Alice"),
            a("Smith,Jones,Taylor,Brown,Williams,Wilson,Johnson,Davies,Robinson,Wright,Thompson,Evans,Walker,White,Roberts,Green,Hall,Wood,Jackson,Clarke,Hughes,Edwards,Hill,Moore,Clark,Harrison,Lewis,Cooper,Ward,Morris")});
        DATA.put("Canada", new String[][]{
            a("Liam,Noah,Ethan,Lucas,Logan,Jacob,Benjamin,Owen,Nathan,Carter,Mason,Jack,Gabriel,Samuel,Dylan,Ryan,Evan,Connor,Declan,Hunter,Tyler,Cole,Brayden,Mitchell,Brendan,Colin,Jordan,Trevor,Graham,Devon"),
            a("Emma,Olivia,Sophia,Charlotte,Ava,Emily,Chloe,Abigail,Ella,Hannah,Madison,Grace,Avery,Lily,Zoe,Brooke,Megan,Paige,Taylor,Jenna,Kaitlyn,Morgan,Alexis,Sydney,Natalie,Shelby,Tessa,Jillian,Brianna,Claire"),
            a("Tremblay,Roy,Gagnon,Bouchard,Gauthier,Morin,Lavoie,Fortin,Gagne,Cote,MacDonald,Campbell,Stewart,Murray,Fraser,Wilson,Martin,Taylor,Brown,Clarke,Anderson,Thompson,Reid,Ross,Sinclair,Mackenzie,Bennett,Hamilton,Graham,Kelly")});
        DATA.put("Australia", new String[][]{
            a("Jack,Oliver,William,Noah,Thomas,James,Lucas,Cooper,Henry,Mitchell,Lachlan,Hamish,Riley,Jayden,Mason,Flynn,Harrison,Archer,Angus,Blake,Callum,Darcy,Finn,Heath,Jarrod,Kane,Luke,Nick,Tom,Zac"),
            a("Charlotte,Olivia,Mia,Ruby,Amelia,Chloe,Sophie,Matilda,Isla,Ella,Grace,Zoe,Harper,Lily,Evie,Jasmine,Georgia,Holly,Alyssa,Bronte,Demi,Imogen,Kayla,Maddison,Natalie,Paige,Sienna,Tahlia,Tegan,Yasmin"),
            a("Smith,Jones,Williams,Brown,Wilson,Taylor,Johnson,White,Martin,Anderson,Thompson,Nguyen,Thomas,Walker,Harris,Lee,Ryan,Robinson,Kelly,King,Davis,Wright,Evans,Roberts,Mitchell,Campbell,Murray,Stewart,Hughes,Collins")});
    }

    static String country(Context c) { return prefs(c).getString("country", COUNTRIES[0]); }
    static String gender(Context c) { return prefs(c).getString("gender", GENDERS[0]); }

    static void choose(Context c, String country, String gender) {
        prefs(c).edit().putString("country", country).putString("gender", gender).apply();
    }

    static int usedCount(Context c) { return prefs(c).getStringSet("used", new HashSet<>()).size(); }
    static void resetUsed(Context c) { prefs(c).edit().remove("used").apply(); }

    /** Next unused name for the saved country and gender, remembered so it never comes again. */
    static synchronized String next(Context c) {
        String[][] d = DATA.get(country(c));
        if (d == null) d = DATA.get(COUNTRIES[0]);
        String[] firsts = "Female".equals(gender(c)) ? d[1] : d[0], lasts = d[2];
        Set<String> used = new HashSet<>(prefs(c).getStringSet("used", new HashSet<>()));
        String name = null;
        for (int tries = 0; tries < 200 && name == null; tries++) {
            String n = firsts[RND.nextInt(firsts.length)] + " " + lasts[RND.nextInt(lasts.length)];
            if (!used.contains(n)) name = n;
        }
        // pairs are running out: scan all of them, then add a middle name
        for (String f : firsts) for (String l : lasts) {
            if (name == null && !used.contains(f + " " + l)) name = f + " " + l;
        }
        for (String f : firsts) for (String m : firsts) for (String l : lasts) {
            if (name == null && !f.equals(m) && !used.contains(f + " " + m + " " + l)) name = f + " " + m + " " + l;
        }
        if (name == null) return null;
        used.add(name);
        prefs(c).edit().putStringSet("used", used).apply();
        return name;
    }

    static String recovery(Context c) { return prefs(c).getString("recovery", ""); }
    static void setRecovery(Context c, String m) { prefs(c).edit().putString("recovery", m).apply(); }

    static int usedMailCount(Context c) { return prefs(c).getStringSet("usedMail", new HashSet<>()).size(); }
    static void resetMail(Context c) { prefs(c).edit().remove("usedMail").apply(); }
    static String lastMail(Context c) { return prefs(c).getString("lastMail", ""); }

    /** New Gmail address from names of the saved country and gender. Never repeats. */
    static synchronized String gmail(Context c) {
        String[][] d = DATA.get(country(c));
        if (d == null) d = DATA.get(COUNTRIES[0]);
        String[] firsts = "Female".equals(gender(c)) ? d[1] : d[0], lasts = d[2];
        Set<String> used = new HashSet<>(prefs(c).getStringSet("usedMail", new HashSet<>()));
        for (int tries = 0; tries < 1000; tries++) {
            String f = firsts[RND.nextInt(firsts.length)].toLowerCase(Locale.ROOT);
            String l = lasts[RND.nextInt(lasts.length)].toLowerCase(Locale.ROOT);
            String sep = RND.nextBoolean() ? "." : "";
            String user = f + sep + l + (100 + RND.nextInt(9900));
            if (user.length() > 30 || used.contains(user)) continue;
            used.add(user);
            String mail = user + "@gmail.com";
            prefs(c).edit().putStringSet("usedMail", used).putString("lastMail", mail).apply();
            return mail;
        }
        return null;
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("names", 0); }
}
