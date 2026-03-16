package eth.likespro.jetbrains.eth.likespro.terminal

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TerminalBufferTest {
    
    @Test
    fun `override should write characters at cursor position`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        
        buffer.override("Hello")
        
        assertEquals("H", buffer.content[0][0].grapheme)
        assertEquals("e", buffer.content[0][1].grapheme)
        assertEquals("l", buffer.content[0][2].grapheme)
        assertEquals("l", buffer.content[0][3].grapheme)
        assertEquals("o", buffer.content[0][4].grapheme)
        assertEquals(Position(5, 0), buffer.cursor.position)
    }
    
    @Test
    fun `override should handle carriage return`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        
        buffer.override("Hello\rWorld")
        
        assertEquals("W", buffer.content[0][0].grapheme)
        assertEquals("o", buffer.content[0][1].grapheme)
        assertEquals("r", buffer.content[0][2].grapheme)
        assertEquals("l", buffer.content[0][3].grapheme)
        assertEquals("d", buffer.content[0][4].grapheme)
    }
    
    @Test
    fun `override should handle line feed`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        
        buffer.override("Hello\nWorld")
        
        assertEquals("H", buffer.content[0][0].grapheme)
        assertEquals("e", buffer.content[0][1].grapheme)
        assertEquals("W", buffer.content[1][5].grapheme)
        assertEquals("o", buffer.content[1][6].grapheme)
        assertEquals(Position(9, 1), buffer.cursor.position)
    }
    
    @Test
    fun `override should handle backspace`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        
        buffer.override("Hello\b\bXY")
        
        assertEquals("H", buffer.content[0][0].grapheme)
        assertEquals("e", buffer.content[0][1].grapheme)
        assertEquals("l", buffer.content[0][2].grapheme)
        assertEquals("X", buffer.content[0][3].grapheme)
        assertEquals("Y", buffer.content[0][4].grapheme)
    }
    
    @Test
    fun `override should handle tab`() {
        val buffer = TerminalBuffer(Dimensions(20, 5), 100)
        
        buffer.override("Hi\tWorld")
        
        assertEquals("H", buffer.content[0][0].grapheme)
        assertEquals("i", buffer.content[0][1].grapheme)
        assertEquals("W", buffer.content[0][8].grapheme)
        assertEquals("o", buffer.content[0][9].grapheme)
    }
    
    @Test
    fun `override should wrap at end of line`() {
        val buffer = TerminalBuffer(Dimensions(5, 5), 100)
        
        buffer.override("Hello World")
        
        assertEquals("H", buffer.content[0][0].grapheme)
        assertEquals("o", buffer.content[0][4].grapheme)
        assertTrue(buffer.content[0].wrapped)
        assertEquals(" ", buffer.content[1][0].grapheme)
        assertTrue(buffer.content[1].wrapping)
        assertEquals("W", buffer.content[1][1].grapheme)
    }
    
    @Test
    fun `override should add new row when at bottom of screen`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 100)
        
        buffer.cursor.position = Position(0, 2)
        buffer.override("Test\nNewLine")
        
        // After "Test\n", cursor is at (4, 2), then moves to (4, 3)
        // "NewLine" starts at (4,3), and after 6 chars reaches (9,3)
        // Last char 'e' wraps to (0,4)
        assertEquals(5, buffer.content.rows.size)
        assertEquals("T", buffer.content[2][0].grapheme)
        assertEquals("N", buffer.content[3][4].grapheme)
        assertEquals("e", buffer.content[4][0].grapheme)
        assertTrue(buffer.content[3].wrapped)
        assertTrue(buffer.content[4].wrapping)
        assertFalse(buffer.content[4].wrapped)
    }
    
    @Test
    fun `insert should shift characters to the right`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        
        buffer.override("Hello")
        buffer.cursor.position = Position(2, 0)
        buffer.insert("XX")
        
        assertEquals("H", buffer.content[0][0].grapheme)
        assertEquals("e", buffer.content[0][1].grapheme)
        assertEquals("X", buffer.content[0][2].grapheme)
        assertEquals("X", buffer.content[0][3].grapheme)
        assertEquals("l", buffer.content[0][4].grapheme)
        assertEquals("l", buffer.content[0][5].grapheme)
        assertEquals("o", buffer.content[0][6].grapheme)
    }
    
    @Test
    fun `insert should handle control characters like override`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        
        buffer.insert("Hi\nWorld")
        
        assertEquals("H", buffer.content[0][0].grapheme)
        assertEquals("i", buffer.content[0][1].grapheme)
        assertEquals("W", buffer.content[1][2].grapheme)
    }
    
    @Test
    fun `wrap pending should be cleared on carriage return`() {
        val buffer = TerminalBuffer(Dimensions(5, 5), 100)
        
        buffer.override("12345")
        assertTrue(buffer.wrapPending)
        
        buffer.override("\r")
        assertFalse(buffer.wrapPending)
        assertEquals(Position(0, 0), buffer.cursor.position)
    }
    
    @Test
    fun `wrap pending should be cleared on line feed`() {
        val buffer = TerminalBuffer(Dimensions(5, 5), 100)
        
        buffer.override("12345")
        assertTrue(buffer.wrapPending)
        
        buffer.override("\n")
        assertFalse(buffer.wrapPending)
    }
    
    @Test
    fun `backspace should not move cursor past column 0`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        
        buffer.override("\b\b\b")
        
        assertEquals(Position(0, 0), buffer.cursor.position)
    }
    
    @Test
    fun `tab should move to next tab stop`() {
        val buffer = TerminalBuffer(Dimensions(20, 5), 100)
        
        buffer.override("123\t")
        assertEquals(Position(8, 0), buffer.cursor.position)
        
        buffer.override("\t")
        assertEquals(Position(16, 0), buffer.cursor.position)
    }
    
    @Test
    fun `tab should not exceed screen width`() {
        val buffer = TerminalBuffer(Dimensions(7, 5), 100)
        
        buffer.cursor.position = Position(5, 0)
        buffer.override("\t")
        
        assertEquals(Position(6, 0), buffer.cursor.position)
    }
    
    @Test
    fun `control characters should be ignored`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        
        buffer.override("A\u0007B\u001BC")
        
        assertEquals("A", buffer.content[0][0].grapheme)
        assertEquals("B", buffer.content[0][1].grapheme)
        assertEquals("C", buffer.content[0][2].grapheme)
        assertEquals(Position(3, 0), buffer.cursor.position)
    }
}
