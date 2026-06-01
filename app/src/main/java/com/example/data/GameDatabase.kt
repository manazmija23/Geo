package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

// Entities
@Entity(tableName = "geo_questions")
data class GeoQuestion(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val questionText: String,
    val option0: String,
    val option1: String,
    val option2: String,
    val option3: String,
    val correctAnswerIndex: Int, // 0 to 3
    val region: String,           // GLOBAL, EUROPE, ASIA, AMERICAS, AFRICA
    val difficulty: Int,          // 1 (Easy), 2 (Medium), 3 (Hard)
    val funFact: String           // Educational trivia content
)

@Entity(tableName = "high_scores")
data class HighScore(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nickname: String,
    val score: Int,
    val region: String,
    val difficultyReached: Int,
    val timestamp: Long = System.currentTimeMillis()
)

// DAOs
@Dao
interface GeoQuestionDao {
    @Query("SELECT * FROM geo_questions WHERE region = :region ORDER BY RANDOM()")
    fun getQuestionsByRegion(region: String): Flow<List<GeoQuestion>>

    @Query("SELECT * FROM geo_questions ORDER BY RANDOM()")
    fun getAllQuestions(): Flow<List<GeoQuestion>>

    @Query("SELECT * FROM geo_questions WHERE region = :region ORDER BY RANDOM()")
    suspend fun getQuestionsByRegionDirect(region: String): List<GeoQuestion>

    @Query("SELECT * FROM geo_questions ORDER BY RANDOM()")
    suspend fun getAllQuestionsDirect(): List<GeoQuestion>

    @Query("SELECT COUNT(*) FROM geo_questions")
    suspend fun getQuestionCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<GeoQuestion>)
}

@Dao
interface HighScoreDao {
    @Query("SELECT * FROM high_scores ORDER BY score DESC LIMIT 15")
    fun getTopScores(): Flow<List<HighScore>>

    @Query("SELECT * FROM high_scores WHERE region = :region ORDER BY score DESC LIMIT 10")
    fun getTopScoresByRegion(region: String): Flow<List<HighScore>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(score: HighScore)

    @Query("SELECT COUNT(*) FROM high_scores")
    suspend fun getHighScoreCount(): Int
}

// Room Database
@Database(entities = [GeoQuestion::class, HighScore::class], version = 2, exportSchema = false)
abstract class GameDatabase : RoomDatabase() {
    abstract fun geoQuestionDao(): GeoQuestionDao
    abstract fun highScoreDao(): HighScoreDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getDatabase(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "geo_arcade_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }

        // Standard pre-populated Retro Question Seed Data
        fun getSeedQuestions(): List<GeoQuestion> = listOf(
            // --- GLOBAL PACK ---
            GeoQuestion(
                questionText = "Which ocean is the deepest in the world?",
                option0 = "Pacific Ocean", option1 = "Atlantic Ocean", option2 = "Indian Ocean", option3 = "Arctic Ocean",
                correctAnswerIndex = 0, region = "GLOBAL", difficulty = 1,
                funFact = "The Mariana Trench in the Pacific Ocean reaches a maximum depth of nearly 36,000 feet (11,000 meters)!"
            ),
            GeoQuestion(
                questionText = "Which river is the longest in the world?",
                option0 = "Nile River", option1 = "Amazon River", option2 = "Yangtze River", option3 = "Mississippi River",
                correctAnswerIndex = 0, region = "GLOBAL", difficulty = 1,
                funFact = "The Nile flows south to north over 4,132 miles (6,650 km), emptying into the Mediterranean Sea."
            ),
            GeoQuestion(
                questionText = "What is the capital city of Australia?",
                option0 = "Canberra", option1 = "Sydney", option2 = "Melbourne", option3 = "Brisbane",
                correctAnswerIndex = 0, region = "GLOBAL", difficulty = 2,
                funFact = "Canberra was selected as a compromise between rival cities Sydney and Melbourne in 1908."
            ),
            GeoQuestion(
                questionText = "What is the smallest independent state on Earth?",
                option0 = "Vatican City", option1 = "Monaco", option2 = "San Marino", option3 = "Nauru",
                correctAnswerIndex = 0, region = "GLOBAL", difficulty = 2,
                funFact = "Vatican City measures less than 0.2 square miles (0.49 sq km) and is completely encircled by Rome, Italy."
            ),
            GeoQuestion(
                questionText = "Which is the tallest mountain above sea level?",
                option0 = "Mount Everest", option1 = "K2", option2 = "Kangchenjunga", option3 = "Lhotse",
                correctAnswerIndex = 0, region = "GLOBAL", difficulty = 1,
                funFact = "Mount Everest lies in the Himalayas on the border of Nepal and China at 29,031.7 feet (8,848.86 m) elevation."
            ),
            GeoQuestion(
                questionText = "Which is the largest hot desert on Earth?",
                option0 = "Sahara Desert", option1 = "Gobi Desert", option2 = "Kalahari Desert", option3 = "Arabian Desert",
                correctAnswerIndex = 0, region = "GLOBAL", difficulty = 1,
                funFact = "The Sahara covers 3.6 million square miles, nearly the same size as the entire United States!"
            ),
            GeoQuestion(
                questionText = "Which island is the largest on Earth?",
                option0 = "Greenland", option1 = "New Guinea", option2 = "Madagascar", option3 = "Borneo",
                correctAnswerIndex = 0, region = "GLOBAL", difficulty = 2,
                funFact = "Greenland has an area of 836,330 square miles, with 80% of its landmass covered by an ice sheet!"
            ),
            GeoQuestion(
                questionText = "Which hot, molten layer lies beneath Earth's crust?",
                option0 = "Mantle", option1 = "Core", option2 = "Outer Core", option3 = "Atmosphere",
                correctAnswerIndex = 0, region = "GLOBAL", difficulty = 2,
                funFact = "The mantle makes up about 84% of Earth's total volume and sits above the core."
            ),
            GeoQuestion(
                questionText = "Which is the saltiest body of water on Earth?",
                option0 = "Don Juan Pond", option1 = "Dead Sea", option2 = "Great Salt Lake", option3 = "Red Sea",
                correctAnswerIndex = 0, region = "GLOBAL", difficulty = 3,
                funFact = "Don Juan Pond in Antarctica has a salinity level of over 40%, far saltier than the Dead Sea!"
            ),
            GeoQuestion(
                questionText = "Which line of latitude splits the Northern and Southern hemispheres?",
                option0 = "Equator", option1 = "Prime Meridian", option2 = "Tropic of Cancer", option3 = "Tropic of Capricorn",
                correctAnswerIndex = 0, region = "GLOBAL", difficulty = 1,
                funFact = "The equator spans approximately 24,901 miles (40,075 km) around the globe."
            ),

            // --- EUROPE PACK ---
            GeoQuestion(
                questionText = "What is the political capital city of Switzerland?",
                option0 = "Bern", option1 = "Zurich", option2 = "Geneva", option3 = "Basel",
                correctAnswerIndex = 0, region = "EUROPE", difficulty = 2,
                funFact = "Bern is Switzerland's 'federal city' (de facto capital) and boasts a gorgeous medieval city center."
            ),
            GeoQuestion(
                questionText = "Which European country hosts the most active volcanoes?",
                option0 = "Iceland", option1 = "Italy", option2 = "Greece", option3 = "Spain",
                correctAnswerIndex = 0, region = "EUROPE", difficulty = 2,
                funFact = "Iceland sits on the Mid-Atlantic Ridge and contains over 30 active volcanic systems."
            ),
            GeoQuestion(
                questionText = "Which river is the longest completely within Europe?",
                option0 = "Volga River", option1 = "Danube River", option2 = "Rhine River", option3 = "Seine River",
                correctAnswerIndex = 0, region = "EUROPE", difficulty = 2,
                funFact = "The Volga is 2,193 miles (3,530 km) long and drains into the Caspian Sea."
            ),
            GeoQuestion(
                questionText = "In which country is the historic Stonehenge monument located?",
                option0 = "United Kingdom", option1 = "Ireland", option2 = "France", option3 = "Germany",
                correctAnswerIndex = 0, region = "EUROPE", difficulty = 1,
                funFact = "Stonehenge is a prehistoric monument in Wiltshire, England, constructed around 3000 BC to 2000 BC."
            ),
            GeoQuestion(
                questionText = "What is the smallest island country inside Europe?",
                option0 = "Malta", option1 = "Liechtenstein", option2 = "Andorra", option3 = "San Marino",
                correctAnswerIndex = 0, region = "EUROPE", difficulty = 3,
                funFact = "Malta sits in the middle of the Mediterranean and is one of the world's smallest yet most densely populated nations."
            ),
            GeoQuestion(
                questionText = "Which sea lies directly between Greece and Turkey?",
                option0 = "Aegean Sea", option1 = "Adriatic Sea", option2 = "Baltic Sea", option3 = "Black Sea",
                correctAnswerIndex = 0, region = "EUROPE", difficulty = 2,
                funFact = "The Aegean Sea is famed for its rich history and thousands of beautiful Cyclades and Dodecanese islands."
            ),
            GeoQuestion(
                questionText = "What is the capital city of Ukraine?",
                option0 = "Kyiv", option1 = "Lviv", option2 = "Odesa", option3 = "Kharkiv",
                correctAnswerIndex = 0, region = "EUROPE", difficulty = 1,
                funFact = "Kyiv is one of the oldest cities in Eastern Europe, dating back to the 5th century."
            ),
            GeoQuestion(
                questionText = "Which European country borders the most other countries (9 in total)?",
                option0 = "Germany", option1 = "France", option2 = "Poland", option3 = "Austria",
                correctAnswerIndex = 0, region = "EUROPE", difficulty = 2,
                funFact = "Germany borders Denmark, Poland, Czechia, Austria, Switzerland, France, Luxembourg, Belgium, and Netherlands."
            ),
            GeoQuestion(
                questionText = "Which active volcano destroyed the ancient city of Pompeii in 79 AD?",
                option0 = "Mount Vesuvius", option1 = "Mount Etna", option2 = "Mount Stromboli", option3 = "Mount Santorini",
                correctAnswerIndex = 0, region = "EUROPE", difficulty = 1,
                funFact = "Mount Vesuvius is the only active volcano on mainland Europe."
            ),
            GeoQuestion(
                questionText = "What ocean lies directly to the west of France and Ireland?",
                option0 = "Atlantic Ocean", option1 = "Arctic Ocean", option2 = "Indian Ocean", option3 = "Pacific Ocean",
                correctAnswerIndex = 0, region = "EUROPE", difficulty = 1,
                funFact = "The North Atlantic Current warms Western Europe, giving it a milder climate than similar latitudes."
            ),

            // --- ASIA PACK ---
            GeoQuestion(
                questionText = "Which Asian city represents the home of the Taj Mahal?",
                option0 = "Agra", option1 = "Mumbai", option2 = "New Delhi", option3 = "Jaipur",
                correctAnswerIndex = 0, region = "ASIA", difficulty = 1,
                funFact = "The Taj Mahal was commissioned by Emperor Shah Jahan in 1632 in Agra to house the tomb of his favorite wife."
            ),
            GeoQuestion(
                questionText = "What is the capital city of Japan?",
                option0 = "Kyoto", option1 = "Tokyo", option2 = "Osaka", option3 = "Yokohama",
                correctAnswerIndex = 1, region = "ASIA", difficulty = 1,
                funFact = "Tokyo is the world's most populous metropolitan area, home to more than 37 million residents."
            ),
            GeoQuestion(
                questionText = "What is the capital city of South Korea?",
                option0 = "Seoul", option1 = "Busan", option2 = "Incheon", option3 = "Daegu",
                correctAnswerIndex = 0, region = "ASIA", difficulty = 1,
                funFact = "Seoul has been a major settlement for over 2,000 years and is bisected by the iconic Han River."
            ),
            GeoQuestion(
                questionText = "Which desert covers northern China and southern Mongolia?",
                option0 = "Gobi Desert", option1 = "Taklamakan Desert", option2 = "Thar Desert", option3 = "Karakum Desert",
                correctAnswerIndex = 0, region = "ASIA", difficulty = 2,
                funFact = "The Gobi is a cold rain shadow desert, home to several important cities along the historic Silk Road."
            ),
            GeoQuestion(
                questionText = "Which majestic volcano is the highest mountain peak in Japan?",
                option0 = "Mount Fuji", option1 = "Mount Aso", option2 = "Mount Kita", option3 = "Mount Ontake",
                correctAnswerIndex = 0, region = "ASIA", difficulty = 1,
                funFact = "Mount Fuji is an exceptionally symmetrical active volcano that has inspired artists for centuries."
            ),
            GeoQuestion(
                questionText = "Which country sits landlocked between China and Russia?",
                option0 = "Mongolia", option1 = "Kazakhstan", option2 = "Nepal", option3 = "Bhutan",
                correctAnswerIndex = 0, region = "ASIA", difficulty = 2,
                funFact = "Mongolia is the world's second-largest landlocked country and has the lowest population density on Earth."
            ),
            GeoQuestion(
                questionText = "Which Asian country has the most islands?",
                option0 = "Indonesia", option1 = "Philippines", option2 = "Japan", option3 = "Maldives",
                correctAnswerIndex = 0, region = "ASIA", difficulty = 2,
                funFact = "Indonesia consists of over 17,000 islands, of which around 6,000 are inhabited!"
            ),
            GeoQuestion(
                questionText = "What is the largest landlocked country in the world?",
                option0 = "Kazakhstan", option1 = "Mongolia", option2 = "Nepal", option3 = "Uzbekistan",
                correctAnswerIndex = 0, region = "ASIA", difficulty = 2,
                funFact = "Kazakhstan stretches from Siberia to the Caspian Sea and is rich in oil and minerals."
            ),
            GeoQuestion(
                questionText = "Which river is the longest in the entire Asian continent?",
                option0 = "Yangtze River", option1 = "Yellow River", option2 = "Mekong River", option3 = "Ganges River",
                correctAnswerIndex = 0, region = "ASIA", difficulty = 2,
                funFact = "The Yangtze flows 3,915 miles (6,300 km) entirely within China."
            ),
            GeoQuestion(
                questionText = "What is the capital city of Vietnam?",
                option0 = "Hanoi", option1 = "Ho Chi Minh City", option2 = "Da Nang", option3 = "Hue",
                correctAnswerIndex = 0, region = "ASIA", difficulty = 1,
                funFact = "Hanoi became the capital of unified Vietnam in 1976 after the end of the Vietnam War."
            ),

            // --- AMERICAS PACK ---
            GeoQuestion(
                questionText = "What is the capital city of Brazil?",
                option0 = "Brasilia", option1 = "Rio de Janeiro", option2 = "Sao Paulo", option3 = "Salvador",
                correctAnswerIndex = 0, region = "AMERICAS", difficulty = 2,
                funFact = "Brasilia is a master-planned city founded in 1960, famous for its majestic modernist architecture."
            ),
            GeoQuestion(
                questionText = "Which South American country is the longest from north to south?",
                option0 = "Chile", option1 = "Argentina", option2 = "Peru", option3 = "Ecuador",
                correctAnswerIndex = 0, region = "AMERICAS", difficulty = 2,
                funFact = "Chile stretches over 2,670 miles (4,300 km) along the Andes but averages only 110 miles (177 km) in width."
            ),
            GeoQuestion(
                questionText = "What is the largest lake entirely within Canada?",
                option0 = "Great Bear Lake", option1 = "Great Slave Lake", option2 = "Lake Winnipeg", option3 = "Lake Superior",
                correctAnswerIndex = 0, region = "AMERICAS", difficulty = 3,
                funFact = "Great Bear Lake is the eighth largest lake globally, located right along the Arctic Circle."
            ),
            GeoQuestion(
                questionText = "Which ancient citadel sits on an Andean peak in Peru?",
                option0 = "Machu Picchu", option1 = "Chichen Itza", option2 = "Tikal", option3 = "Palenque",
                correctAnswerIndex = 0, region = "AMERICAS", difficulty = 1,
                funFact = "Machu Picchu is a 15th-century Inca citadel built at 7,970 feet (2,430 meters) above sea level."
            ),
            GeoQuestion(
                questionText = "What is the official capital city of Canada?",
                option0 = "Ottawa", option1 = "Toronto", option2 = "Vancouver", option3 = "Montreal",
                correctAnswerIndex = 0, region = "AMERICAS", difficulty = 2,
                funFact = "Queen Victoria chose Ottawa as the capital due to its strategic position between French and British areas."
            ),
            GeoQuestion(
                questionText = "Which shipping canal connects the Atlantic and Pacific oceans in Central America?",
                option0 = "Panama Canal", option1 = "Suez Canal", option2 = "Erie Canal", option3 = "Kiel Canal",
                correctAnswerIndex = 0, region = "AMERICAS", difficulty = 1,
                funFact = "The 51-mile Panama Canal was completed in 1914 and drastically shortened transit times for cargo ships."
            ),
            GeoQuestion(
                questionText = "Which country contains the largest portion of the Amazon rainforest?",
                option0 = "Brazil", option1 = "Colombia", option2 = "Peru", option3 = "Venezuela",
                correctAnswerIndex = 0, region = "AMERICAS", difficulty = 1,
                funFact = "The Amazon rainforest covers over 2.1 million square miles, primarily within Brazil."
            ),
            GeoQuestion(
                questionText = "What is the capital city of Peru?",
                option0 = "Lima", option1 = "Cusco", option2 = "Arequipa", option3 = "Trujillo",
                correctAnswerIndex = 0, region = "AMERICAS", difficulty = 1,
                funFact = "Lima was founded by Spanish conquistador Francisco Pizarro in 1535 as the 'City of the Kings'."
            ),
            GeoQuestion(
                questionText = "Which mountain range is the longest continental range in the world?",
                option0 = "Andes", option1 = "Rockies", option2 = "Appalachians", option3 = "Cascades",
                correctAnswerIndex = 0, region = "AMERICAS", difficulty = 1,
                funFact = "The Andes extend over 4,300 miles (7,000 km) across seven South American countries."
            ),
            GeoQuestion(
                questionText = "What is the official currency of Mexico?",
                option0 = "Peso", option1 = "Dollar", option2 = "Real", option3 = "Bolivar",
                correctAnswerIndex = 0, region = "AMERICAS", difficulty = 1,
                funFact = "The Mexican Peso was the first currency to use the '$' symbol, even before the US Dollar."
            ),

            // --- AFRICA PACK ---
            GeoQuestion(
                questionText = "What matches the highest mountain peak in the African continent?",
                option0 = "Mount Kilimanjaro", option1 = "Mount Kenya", option2 = "Atlas Mountains", option3 = "Mount Stanley",
                correctAnswerIndex = 0, region = "AFRICA", difficulty = 1,
                funFact = "Mount Kilimanjaro in Tanzania is a dormant volcano rising 19,341 feet (5,895 meters) above sea level."
            ),
            GeoQuestion(
                questionText = "What is the largest lake in the African continent?",
                option0 = "Lake Victoria", option1 = "Lake Tanganyika", option2 = "Lake Malawi", option3 = "Lake Chad",
                correctAnswerIndex = 0, region = "AFRICA", difficulty = 2,
                funFact = "Lake Victoria is the world's largest tropical lake, shared by Uganda, Kenya, and Tanzania."
            ),
            GeoQuestion(
                questionText = "What represents the capital city of Egypt?",
                option0 = "Cairo", option1 = "Alexandria", option2 = "Giza", option3 = "Luxor",
                correctAnswerIndex = 0, region = "AFRICA", difficulty = 1,
                funFact = "Cairo is nicknamed 'The City of a Thousand Minarets' for its stunning Islamic architecture."
            ),
            GeoQuestion(
                questionText = "Which ocean borders Africa directly to the east?",
                option0 = "Indian Ocean", option1 = "Atlantic Ocean", option2 = "Pacific Ocean", option3 = "Arctic Ocean",
                correctAnswerIndex = 0, region = "AFRICA", difficulty = 1,
                funFact = "The warm waters of the Indian Ocean border the eastern coastlines of Somalia, Kenya, Tanzania, and Mozambique."
            ),
            GeoQuestion(
                questionText = "What is the official currency of South Africa?",
                option0 = "Rand", option1 = "Dollar", option2 = "Pound", option3 = "Shilling",
                correctAnswerIndex = 0, region = "AFRICA", difficulty = 2,
                funFact = "The South African Rand (ZAR) was introduced in 1961, replacing the South African pound."
            ),
            GeoQuestion(
                questionText = "Which majestic African river is famous for Victoria Falls?",
                option0 = "Zambezi River", option1 = "Nile River", option2 = "Congo River", option3 = "Niger River",
                correctAnswerIndex = 0, region = "AFRICA", difficulty = 2,
                funFact = "The Zambezi feeds the Victoria Falls, which is the world's largest sheet of falling water."
            ),
            GeoQuestion(
                questionText = "Which country is the most populous in Africa?",
                option0 = "Nigeria", option1 = "Egypt", option2 = "Ethiopia", option3 = "South Africa",
                correctAnswerIndex = 0, region = "AFRICA", difficulty = 2,
                funFact = "Nigeria has a population of over 210 million people and is a global cultural powerhouse."
            ),
            GeoQuestion(
                questionText = "What is the official capital city of Morocco?",
                option0 = "Rabat", option1 = "Casablanca", option2 = "Marrakech", option3 = "Fez",
                correctAnswerIndex = 0, region = "AFRICA", difficulty = 2,
                funFact = "Rabat is a UNESCO World Heritage site featuring beautiful historical monuments and green spaces."
            ),
            GeoQuestion(
                questionText = "Which desert is the oldest desert on Earth, located in southwestern Africa?",
                option0 = "Namib Desert", option1 = "Kalahari Desert", option2 = "Sahara Desert", option3 = "Mojave Desert",
                correctAnswerIndex = 0, region = "AFRICA", difficulty = 3,
                funFact = "The Namib Desert has been dry for at least 55 million years and features some of the world's tallest dunes!"
            ),
            GeoQuestion(
                questionText = "Which city serves as the administrative capital of South Africa?",
                option0 = "Pretoria", option1 = "Cape Town", option2 = "Bloemfontein", option3 = "Johannesburg",
                correctAnswerIndex = 0, region = "AFRICA", difficulty = 2,
                funFact = "South Africa is unique for having three capitals: Pretoria (executive), Cape Town (legislative), and Bloemfontein (judicial)."
            ),

            // --- FLAGS PACK (10 QUESTIONS) ---
            GeoQuestion(
                questionText = "🇧🇩",
                option0 = "Bangladesh", option1 = "Japan", option2 = "Palau", option3 = "Tunisia",
                correctAnswerIndex = 0, region = "FLAGS", difficulty = 1,
                funFact = "The red disc on the flag of Bangladesh 🇧🇩 represents the sun rising over Bengal, and the green symbolizes lushness."
            ),
            GeoQuestion(
                questionText = "🇷🇴",
                option0 = "Romania", option1 = "France", option2 = "Italy", option3 = "Belgium",
                correctAnswerIndex = 0, region = "FLAGS", difficulty = 2,
                funFact = "Romania's flag 🇷🇴 is nearly identical to Chad's, differing slightly in the exact shade of cobalt blue."
            ),
            GeoQuestion(
                questionText = "🇱🇧",
                option0 = "Lebanon", option1 = "Cyprus", option2 = "Canada", option3 = "Nepal",
                correctAnswerIndex = 0, region = "FLAGS", difficulty = 1,
                funFact = "The green cedar tree on Lebanon's flag 🇱🇧 represents holiness, eternity, and peace."
            ),
            GeoQuestion(
                questionText = "🇪🇺",
                option0 = "European Union", option1 = "United Kingdom", option2 = "Iceland", option3 = "Kosovo",
                correctAnswerIndex = 0, region = "FLAGS", difficulty = 1,
                funFact = "The stars on the EU flag 🇪🇺 symbolize unity, solidarity, and harmony among the peoples of Europe."
            ),
            GeoQuestion(
                questionText = "🇲🇲",
                option0 = "Myanmar", option1 = "Ghana", option2 = "Senegal", option3 = "Cameroon",
                correctAnswerIndex = 0, region = "FLAGS", difficulty = 2,
                funFact = "Myanmar's current flag 🇲🇲 was adopted in 2010 to symbolize the union of its historic states."
            ),
            GeoQuestion(
                questionText = "🇻🇳",
                option0 = "Vietnam", option1 = "China", option2 = "Turkey", option3 = "Morocco",
                correctAnswerIndex = 0, region = "FLAGS", difficulty = 1,
                funFact = "The golden star in Vietnam's flag 🇻🇳 represents the working class, peasants, soldiers, and intellectuals."
            ),
            GeoQuestion(
                questionText = "🇳🇵",
                option0 = "Nepal", option1 = "Switzerland", option2 = "Vatican City", option3 = "Bhutan",
                correctAnswerIndex = 0, region = "FLAGS", difficulty = 2,
                funFact = "Nepal's flag 🇳🇵 unique double-triangle shape represents the Himalayas and its two major religions."
            ),
            GeoQuestion(
                questionText = "🇰🇿",
                option0 = "Kazakhstan", option1 = "Kyrgyzstan", option2 = "Mongolia", option3 = "Tajikistan",
                correctAnswerIndex = 0, region = "FLAGS", difficulty = 3,
                funFact = "The Kazakh flag 🇰🇿 uses sky-blue to represent Turkic unity, and the eagle represents freedom and power."
            ),
            GeoQuestion(
                questionText = "🇧🇷",
                option0 = "Brazil", option1 = "Jamaica", option2 = "Gabon", option3 = "South Africa",
                correctAnswerIndex = 0, region = "FLAGS", difficulty = 1,
                funFact = "Brazil's starry sky on the flag 🇧🇷 depicts the night sky over Rio de Janeiro on November 15, 1889."
            ),
            GeoQuestion(
                questionText = "🇨🇦",
                option0 = "Canada", option1 = "Peru", option2 = "Switzerland", option3 = "Austria",
                correctAnswerIndex = 0, region = "FLAGS", difficulty = 1,
                funFact = "The National Flag of Canada 🇨🇦, also known as the Maple Leaf, was officially adopted in 1965."
            )
        )
    }
}
