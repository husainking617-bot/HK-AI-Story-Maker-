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
        assertFalse(CharacterActionClassifier.isRunning("He sat quietly"))
        assertFalse(CharacterActionClassifier.isWalking("He is dancing"))
    }
}
