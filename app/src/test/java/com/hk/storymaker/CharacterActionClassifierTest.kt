package com.hk.storymaker

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterActionClassifierTest {
    @Test
    fun detectsJumpingInRomanHindiEnglishAndUrdu() {
        assertTrue(CharacterActionClassifier.isJumping("Woh kooda aur bhaaga"))
        assertTrue(CharacterActionClassifier.isJumping("The boy jumped over it"))
        assertTrue(CharacterActionClassifier.isJumping("وہ چھلانگ لگا کر آگے بڑھا"))
        assertFalse(CharacterActionClassifier.isJumping("The boy walked home"))
    }

    @Test
    fun detectsDancingInRomanHindiEnglishAndUrdu() {
        assertTrue(CharacterActionClassifier.isDancing("Ladka naacha"))
        assertTrue(CharacterActionClassifier.isDancing("She is dancing"))
        assertTrue(CharacterActionClassifier.isDancing("اس نے رقص کیا"))
        assertFalse(CharacterActionClassifier.isDancing("She is reading"))
    }

    @Test
    fun detectsPointingInRomanHindiEnglishAndUrdu() {
        assertTrue(CharacterActionClassifier.isPointing("Usne ishara kiya"))
        assertTrue(CharacterActionClassifier.isPointing("He pointed at the door"))
        assertTrue(CharacterActionClassifier.isPointing("اس نے انگلی اٹھائی"))
        assertFalse(CharacterActionClassifier.isPointing("He sat quietly"))
    }

    @Test
    fun detectsRunningWalkingWavingAndTalking() {
        assertTrue(CharacterActionClassifier.isRunning("Woh daud raha tha"))
        assertTrue(CharacterActionClassifier.isRunning("The child is sprinting"))
        assertTrue(CharacterActionClassifier.isWalking("Woh chalne laga"))
        assertTrue(CharacterActionClassifier.isWalking("She walked home"))
        assertTrue(CharacterActionClassifier.isWaving("Usne haath hilaya"))
        assertTrue(CharacterActionClassifier.isWaving("He is waving goodbye"))
        assertTrue(CharacterActionClassifier.isTalking("Usne jawab diya"))
        assertTrue(CharacterActionClassifier.isTalking("She is speaking"))
        assertTrue(CharacterActionClassifier.isTalking("The child whispered, \"I found it!\""))
        assertTrue(CharacterActionClassifier.isTalking("اس نے کہا، \"میں آ گیا\""))
        assertFalse(CharacterActionClassifier.isTalking("The child walked into the room"))
        assertFalse(CharacterActionClassifier.isRunning("He sat quietly"))
        assertFalse(CharacterActionClassifier.isWalking("He is dancing"))
    }
    @Test
    fun detectsTypingInRomanHindiEnglishAndUrdu() {
        assertTrue(CharacterActionClassifier.isTyping("Woh laptop par type kar raha tha"))
        assertTrue(CharacterActionClassifier.isTyping("She was typing on a keyboard"))
        assertTrue(CharacterActionClassifier.isTyping("وہ کی بورڈ پر ٹائپ کر رہا تھا"))
        assertFalse(CharacterActionClassifier.isTyping("He was reading a book"))
    }

    @Test
    fun detectsWritingInRomanHindiEnglishAndUrdu() {
        assertTrue(CharacterActionClassifier.isWriting("Woh copy mein likh raha tha"))
        assertTrue(CharacterActionClassifier.isWriting("She was writing notes"))
        assertTrue(CharacterActionClassifier.isWriting("وہ قلم سے لکھ رہا تھا"))
        assertFalse(CharacterActionClassifier.isWriting("He was reading a book"))
    }

    @Test
    fun detectsReadingInRomanHindiEnglishAndUrdu() {
        assertTrue(CharacterActionClassifier.isReading("Woh kitaab padh raha tha"))
        assertTrue(CharacterActionClassifier.isReading("She is reading a book"))
        assertTrue(CharacterActionClassifier.isReading("وہ کتاب پڑھ رہا تھا"))
        assertFalse(CharacterActionClassifier.isReading("He was running outside"))
    }

    @Test
    fun detectsPrayerAndDuaInRomanHindiEnglishAndUrdu() {
        assertTrue(CharacterActionClassifier.isPraying("Usne haath utha kar dua maangi"))
        assertTrue(CharacterActionClassifier.isPraying("He was praying quietly"))
        assertTrue(CharacterActionClassifier.isPraying("اس نے دعا مانگی"))
        assertFalse(CharacterActionClassifier.isPraying("He was walking home"))
    }

    @Test
    fun detectsClappingInRomanHindiEnglishAndUrdu() {
        assertTrue(CharacterActionClassifier.isClapping("Sab taaliyan baja rahe the"))
        assertTrue(CharacterActionClassifier.isClapping("The audience was clapping"))
        assertTrue(CharacterActionClassifier.isClapping("لوگ تالیاں بجا رہے تھے"))
        assertFalse(CharacterActionClassifier.isClapping("The audience was sitting quietly"))
    }

    @Test
    fun detectsSittingAndLookingInThreeLanguages() {
        assertTrue(CharacterActionClassifier.isSitting("Woh kursi par baitha"))
        assertTrue(CharacterActionClassifier.isSitting("She sat down"))
        assertTrue(CharacterActionClassifier.isSitting("وہ بیٹھ گیا"))
        assertTrue(CharacterActionClassifier.isLooking("Woh mudkar dekha"))
        assertTrue(CharacterActionClassifier.isLooking("He is looking at the sky"))
        assertTrue(CharacterActionClassifier.isLooking("وہ آسمان کی طرف دیکھ رہا ہے"))
        assertFalse(CharacterActionClassifier.isLooking("He is sleeping"))
    }

    @Test
    fun detectsFacialEmotionsInThreeLanguages() {
        assertTrue(CharacterActionClassifier.isHappy("Woh khush hua"))
        assertTrue(CharacterActionClassifier.isHappy("She smiled"))
        assertTrue(CharacterActionClassifier.isHappy("وہ خوش ہوا"))
        assertTrue(CharacterActionClassifier.isSad("Woh udaas tha"))
        assertTrue(CharacterActionClassifier.isSad("He was crying"))
        assertTrue(CharacterActionClassifier.isSad("وہ اداس تھا"))
        assertTrue(CharacterActionClassifier.isAngry("Use gussa aaya"))
        assertTrue(CharacterActionClassifier.isAngry("He shouted angrily"))
        assertTrue(CharacterActionClassifier.isAngry("اسے غصہ آیا"))
        assertTrue(CharacterActionClassifier.isSurprised("Woh hairan hua"))
        assertTrue(CharacterActionClassifier.isSurprised("She was shocked"))
        assertTrue(CharacterActionClassifier.isSurprised("وہ حیران ہوا"))
        assertFalse(CharacterActionClassifier.isHappy("He is sleeping"))
    }
}
