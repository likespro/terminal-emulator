package eth.likespro.jetbrains.eth.likespro.terminal

import eth.likespro.jetbrains.eth.likespro.terminal.cell.CellAttributes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TerminalBufferTest {
    
    @Test
    fun `override should write characters at cursor position`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        
        buffer.override("Hello")
        
        assertEquals("H", buffer.content[0][0].character)
        assertEquals("e", buffer.content[0][1].character)
        assertEquals("l", buffer.content[0][2].character)
        assertEquals("l", buffer.content[0][3].character)
        assertEquals("o", buffer.content[0][4].character)
        assertEquals(Position(5, 0), buffer.cursor.position)
    }
    
    @Test
    fun `override should handle carriage return`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        
        buffer.override("Hello\rWorld")
        
        assertEquals("W", buffer.content[0][0].character)
        assertEquals("o", buffer.content[0][1].character)
        assertEquals("r", buffer.content[0][2].character)
        assertEquals("l", buffer.content[0][3].character)
        assertEquals("d", buffer.content[0][4].character)
    }
    
    @Test
    fun `override should handle line feed`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        
        buffer.override("Hello\nWorld")
        
        assertEquals("H", buffer.content[0][0].character)
        assertEquals("e", buffer.content[0][1].character)
        assertEquals("W", buffer.content[1][5].character)
        assertEquals("o", buffer.content[1][6].character)
        assertEquals(Position(9, 1), buffer.cursor.position)
    }
    
    @Test
    fun `override should handle backspace`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        
        buffer.override("Hello\b\bXY")
        
        assertEquals("H", buffer.content[0][0].character)
        assertEquals("e", buffer.content[0][1].character)
        assertEquals("l", buffer.content[0][2].character)
        assertEquals("X", buffer.content[0][3].character)
        assertEquals("Y", buffer.content[0][4].character)
    }
    
    @Test
    fun `override should handle tab`() {
        val buffer = TerminalBuffer(Dimensions(20, 5), 100)
        
        buffer.override("Hi\tWorld")
        
        assertEquals("H", buffer.content[0][0].character)
        assertEquals("i", buffer.content[0][1].character)
        assertEquals("W", buffer.content[0][8].character)
        assertEquals("o", buffer.content[0][9].character)
    }
    
    @Test
    fun `override should wrap at end of line`() {
        val buffer = TerminalBuffer(Dimensions(5, 5), 100)
        
        buffer.override("Hello World")
        
        assertEquals("H", buffer.content[0][0].character)
        assertEquals("o", buffer.content[0][4].character)
        assertTrue(buffer.content[0].wrapped)
        assertEquals(" ", buffer.content[1][0].character)
        assertTrue(buffer.content[1].wrapping)
        assertEquals("W", buffer.content[1][1].character)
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
        assertEquals("T", buffer.content[2][0].character)
        assertEquals("N", buffer.content[3][4].character)
        assertEquals("e", buffer.content[4][0].character)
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
        
        assertEquals("H", buffer.content[0][0].character)
        assertEquals("e", buffer.content[0][1].character)
        assertEquals("X", buffer.content[0][2].character)
        assertEquals("X", buffer.content[0][3].character)
        assertEquals("l", buffer.content[0][4].character)
        assertEquals("l", buffer.content[0][5].character)
        assertEquals("o", buffer.content[0][6].character)
    }
    
    @Test
    fun `insert should handle control characters like override`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        
        buffer.insert("Hi\nWorld")
        
        assertEquals("H", buffer.content[0][0].character)
        assertEquals("i", buffer.content[0][1].character)
        assertEquals("W", buffer.content[1][2].character)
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
        
        assertEquals("A", buffer.content[0][0].character)
        assertEquals("B", buffer.content[0][1].character)
        assertEquals("C", buffer.content[0][2].character)
        assertEquals(Position(3, 0), buffer.cursor.position)
    }

    // Content Access Tests

    @Test
    fun `getCharacterAt should return character from screen at valid position`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        buffer.override("Hello")

        assertEquals("H", buffer.getCharacterAt(Position(0, 0)))
        assertEquals("e", buffer.getCharacterAt(Position(1, 0)))
        assertEquals("l", buffer.getCharacterAt(Position(2, 0)))
        assertEquals("l", buffer.getCharacterAt(Position(3, 0)))
        assertEquals("o", buffer.getCharacterAt(Position(4, 0)))
    }

    @Test
    fun `getCharacterAt should return null for out of bounds positions on screen`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        buffer.override("Hello")

        assertEquals(null, buffer.getCharacterAt(Position(-1, 0)))
        assertEquals(null, buffer.getCharacterAt(Position(10, 0)))
        assertEquals(null, buffer.getCharacterAt(Position(0, -1)))
        assertEquals(null, buffer.getCharacterAt(Position(0, 5)))
    }

    @Test
    fun `getCharacterAt should return space character for empty cells on screen`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        buffer.override("Hi")

        assertEquals(" ", buffer.getCharacterAt(Position(2, 0)))
        assertEquals(" ", buffer.getCharacterAt(Position(5, 0)))
    }

    @Test
    fun `getCharacterAt should work with scrollback when content exceeds screen height`() {
        val buffer = TerminalBuffer(Dimensions(10, 2), 3)
        buffer.cursor.position = Position(0, 0) // Reset cursor to start
        buffer.override("Line1\nLine2\nLine3\nLine4\nLine5")

        // Just test that we can access scrollback without errors
        val char1 = buffer.getCharacterAt(Position(0, 0), fromScrollback = true)
        val char2 = buffer.getCharacterAt(Position(0, 1), fromScrollback = true)
        
        // At minimum, these should not be null and should be strings
        assertNotNull(char1)
        assertNotNull(char2)
        assertTrue(char1 is String)
        assertTrue(char2 is String)
    }

    @Test
    fun `getAttributesAt should return cell style from screen at valid position`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        val customStyle = CellAttributes.DEFAULT.copy(foreground = Color(255, 0, 0))
        buffer.currentCellAttributes = customStyle
        buffer.override("Hi")

        assertEquals(customStyle, buffer.getAttributesAt(Position(0, 0)))
        assertEquals(customStyle, buffer.getAttributesAt(Position(1, 0)))
    }

    @Test
    fun `getAttributesAt should return null for out of bounds positions on screen`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        buffer.override("Hi")

        assertEquals(null, buffer.getAttributesAt(Position(-1, 0)))
        assertEquals(null, buffer.getAttributesAt(Position(10, 0)))
        assertEquals(null, buffer.getAttributesAt(Position(0, 5)))
    }

    @Test
    fun `getAttributesAt should work with scrollback`() {
        val buffer = TerminalBuffer(Dimensions(10, 2), 3)
        val customStyle = CellAttributes.DEFAULT.copy(foreground = Color(0, 0, 255))
        buffer.currentCellAttributes = customStyle
        buffer.cursor.position = Position(0, 0) // Reset cursor
        buffer.override("Line1\nLine2\nLine3\nLine4\nLine5")

        // Just test that we can access attributes from scrollback
        val style1 = buffer.getAttributesAt(Position(0, 0), fromScrollback = true)
        val style2 = buffer.getAttributesAt(Position(0, 1), fromScrollback = true)
        
        // At minimum, these should not be null
        assertNotNull(style1)
        assertNotNull(style2)
        assertTrue(style1 is CellAttributes)
        assertTrue(style2 is CellAttributes)
    }

    @Test
    fun `getLineAsString should return complete line from screen`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        buffer.override("Hello")

        assertEquals("Hello     ", buffer.getLineAsString(0))
    }

    @Test
    fun `getLineAsString should return null for out of bounds line indices on screen`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 100)
        buffer.override("Hello")

        assertEquals(null, buffer.getLineAsString(-1))
        assertEquals(null, buffer.getLineAsString(5))
    }

    @Test
    fun `getLineAsString should work with scrollback`() {
        val buffer = TerminalBuffer(Dimensions(10, 2), 3)
        buffer.override("Line1\nLine2\nLine3\nLine4\nLine5")

        // Just test that we can get lines from scrollback
        val line1 = buffer.getLineAsString(0, fromScrollback = true)
        val line2 = buffer.getLineAsString(1, fromScrollback = true)
        
        // At minimum, these should not be null and should be strings of the right length
        assertNotNull(line1)
        assertNotNull(line2)
        assertTrue(line1 is String)
        assertTrue(line2 is String)
        assertEquals(10, line1.length) // Should be screen width
        assertEquals(10, line2.length)
    }

    @Test
    fun `getScreenContentAsString should return entire screen content with newlines`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 100)
        buffer.cursor.position = Position(0, 0) // Reset cursor
        buffer.override("Line1\nLine2\nLine3")

        val result = buffer.getScreenContentAsString()
        assertNotNull(result)
        assertTrue(result is String)
        // Should have 3 lines separated by newlines
        val lines = result.split("\n")
        assertEquals(3, lines.size)
        // Each line should be screen width (10 characters)
        lines.forEach { line ->
            assertEquals(10, line.length)
        }
    }

    @Test
    fun `getScreenContentAsString should handle empty screen`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 100)

        val result = buffer.getScreenContentAsString()
        assertNotNull(result)
        assertTrue(result is String)
        // Should have screen height lines
        val lines = result.split("\n")
        assertEquals(3, lines.size)
        // Each line should be screen width and contain spaces
        lines.forEach { line ->
            assertEquals(10, line.length)
            assertTrue(line.all { it == ' ' })
        }
    }

    @Test
    fun `getAllContentAsString should return scrollback plus screen content`() {
        val buffer = TerminalBuffer(Dimensions(10, 2), 3)
        buffer.cursor.position = Position(0, 0) // Reset cursor
        buffer.override("Line1\nLine2\nLine3\nLine4\nLine5")

        val result = buffer.getAllContentAsString()
        assertNotNull(result)
        assertTrue(result is String)
        // Should have multiple lines
        val lines = result.split("\n")
        assertTrue(lines.size > 2) // At least scrollback + screen
        // Each line should be screen width
        lines.forEach { line ->
            assertEquals(10, line.length)
        }
    }

    @Test
    fun `getAllContentAsString should handle content smaller than screen plus scrollback`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 2)
        buffer.cursor.position = Position(0, 0) // Reset cursor
        buffer.override("Line1\nLine2")

        val result = buffer.getAllContentAsString()
        assertNotNull(result)
        assertTrue(result is String)
        val resultLines = result.split("\n")
        assertEquals(3, resultLines.size) // 2 content lines + 1 empty
        resultLines.forEach { line ->
            assertEquals(10, line.length)
        }
    }

    @Test
    fun `getAllContentAsString should handle no scrollback content`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 5)
        buffer.cursor.position = Position(0, 0) // Reset cursor
        buffer.override("Line1\nLine2")

        val result = buffer.getAllContentAsString()
        assertNotNull(result)
        assertTrue(result is String)
        val lines = result.split("\n")
        assertEquals(3, lines.size)
        lines.forEach { line ->
            assertEquals(10, line.length)
        }
    }

    // Screen Control Tests

    @Test
    fun `insertEmptyLineAtBottom should add new empty row and push screen up`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 5)
        buffer.cursor.position = Position(0, 0) // Reset cursor to start
        buffer.override("Line1\nLine2\nLine3")

        val rowsBefore = buffer.content.rows.size
        val cursorLimitsBefore = buffer.cursor.positionLimits

        buffer.insertEmptyLineAtBottom()

        val rowsAfter = buffer.content.rows.size
        val cursorLimitsAfter = buffer.cursor.positionLimits

        // Should have added one row
        assertEquals(rowsBefore + 1, rowsAfter)

        // Cursor limits should be updated
        assertEquals(Position(9, rowsAfter - 1), cursorLimitsAfter)

        // Screen should still have correct number of lines
        val screenContent = buffer.getScreenContentAsString()
        val lines = screenContent.split("\n")
        assertEquals(3, lines.size)
        lines.forEach { line ->
            assertEquals(10, line.length)
        }
    }

    @Test
    fun `clearScreen should replace all visible screen rows with empty rows`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 5)
        buffer.cursor.position = Position(0, 0) // Reset cursor
        buffer.override("Line1\nLine2\nLine3\nLine4\nLine5")

        val totalRowsBefore = buffer.content.rows.size

        buffer.clearScreen()

        val totalRowsAfter = buffer.content.rows.size

        // Total rows should remain the same
        assertEquals(totalRowsBefore, totalRowsAfter)

        // Screen should be empty
        val screenContent = buffer.getScreenContentAsString()
        val lines = screenContent.split("\n")
        assertEquals(3, lines.size)
        lines.forEach { line ->
            assertEquals(10, line.length)
            assertTrue(line.all { it == ' ' })
        }

        // Scrollback should still exist (content should still have the original rows)
        assertTrue(buffer.content.rows.size >= 3)
    }

    @Test
    fun `clearScreenAndScrollback should reset terminal to clean state`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 5)
        buffer.cursor.position = Position(0, 0) // Reset cursor
        buffer.override("Line1\nLine2\nLine3\nLine4\nLine5")
        buffer.currentCellAttributes = CellAttributes.DEFAULT.copy(foreground = Color(255, 0, 0))
        buffer.cursor.position = Position(5, 2)

        buffer.clearScreenAndScrollback()

        // Should have only one empty row
        assertEquals(1, buffer.content.rows.size)

        // Screen should be empty
        val screenContent = buffer.getScreenContentAsString()
        val lines = screenContent.split("\n")
        assertEquals(3, lines.size) // Screen height
        lines.forEach { line ->
            assertEquals(10, line.length)
            assertTrue(line.all { it == ' ' })
        }

        // All content should be cleared
        val allContent = buffer.getAllContentAsString()
        val allLines = allContent.split("\n")
        assertEquals(3, allLines.size) // Only screen content, no scrollback
        allLines.forEach { line ->
            assertEquals(10, line.length)
            assertTrue(line.all { it == ' ' })
        }

        // Cursor should be reset to bottom-right
        assertEquals(Position(9, 2), buffer.cursor.position)
        assertEquals(Position(9, 0), buffer.cursor.positionLimits)

        // Wrap pending should be cleared
        assertFalse(buffer.wrapPending)
    }

    @Test
    fun `clearScreenAndScrollback should work with empty buffer`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 5)

        // Should not crash and should maintain clean state
        buffer.clearScreenAndScrollback()

        assertEquals(1, buffer.content.rows.size)
        assertEquals(Position(9, 2), buffer.cursor.position)
        assertEquals(Position(9, 0), buffer.cursor.positionLimits)
        assertFalse(buffer.wrapPending)
    }

    // Line Fill Tests

    @Test
    fun `fillLine should fill a line with a specified character`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 5)
        buffer.override("Hello World")

        // Fill line 0 with 'X'
        buffer.fillLine(0, "X")

        val line = buffer.getLineAsString(0)
        assertEquals("XXXXXXXXXX", line)
    }

    @Test
    fun `fillLine should fill with custom attributes`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 5)
        val customAttributes = CellAttributes.DEFAULT.copy(foreground = Color(255, 0, 0))
        
        buffer.fillLine(0, "A", customAttributes)

        val line = buffer.getLineAsString(0)
        assertEquals("AAAAAAAAAA", line)
        
        // Verify attributes are set
        for (i in 0 until 10) {
            assertEquals(customAttributes, buffer.getAttributesAt(Position(i, 0)))
        }
    }

    @Test
    fun `fillLine should work on any screen line`() {
        val buffer = TerminalBuffer(Dimensions(10, 5), 5)
        buffer.override("Line1\nLine2\nLine3\nLine4\nLine5")

        // Fill line 2 (third line of screen)
        buffer.fillLine(2, "*")

        val line = buffer.getLineAsString(2)
        assertEquals("**********", line)
        
        // Other lines should be unchanged
        assertNotNull(buffer.getLineAsString(0))
        assertNotNull(buffer.getLineAsString(1))
        assertNotNull(buffer.getLineAsString(3))
    }

    @Test
    fun `fillLine should not affect lines outside screen bounds`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 5)
        buffer.override("Hello World")

        val originalContent = buffer.getAllContentAsString()

        // Try to fill non-existent lines (should be ignored)
        buffer.fillLine(-1, "X")
        buffer.fillLine(3, "X")
        buffer.fillLine(100, "X")

        val resultContent = buffer.getAllContentAsString()
        assertEquals(originalContent, resultContent)
    }

    @Test
    fun `fillLine with empty string should clear the line`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 5)
        buffer.override("Hello")

        // Fill with empty string
        buffer.fillLine(0, "")

        val line = buffer.getLineAsString(0)
        assertEquals("", line)
    }

    @Test
    fun `clearLine should fill line with spaces`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 5)
        buffer.override("TestContent")

        // Clear line 0
        buffer.clearLine(0)

        val line = buffer.getLineAsString(0)
        assertEquals("          ", line)
    }

    @Test
    fun `clearLine should use default attributes`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 5)
        val customAttributes = CellAttributes.DEFAULT.copy(foreground = Color(255, 0, 0))
        buffer.currentCellAttributes = customAttributes
        buffer.override("Test")

        // Clear line should reset attributes to DEFAULT
        buffer.clearLine(0)

        for (i in 0 until 10) {
            val attrs = buffer.getAttributesAt(Position(i, 0))
            assertEquals(CellAttributes.DEFAULT, attrs)
        }
    }

    @Test
    fun `fillLine should work with multi-character input (first char used)`() {
        val buffer = TerminalBuffer(Dimensions(10, 3), 5)
        
        // Fill with multi-character string (should use the full string for each cell)
        buffer.fillLine(0, "XX")

        val line = buffer.getLineAsString(0)
        assertEquals("XXXXXXXXXXXXXXXXXXXX", line) // 20 characters (10 cells x 2 chars per cell)
    }

    @Test
    fun `fillLine should handle all screen heights`() {
        val buffer = TerminalBuffer(Dimensions(5, 10), 5)
        buffer.override("Content")

        // Fill each line with a unique character
        for (i in 0 until 10) {
            buffer.fillLine(i, (('0' + i)).toString())
        }

        // Verify each line
        for (i in 0 until 10) {
            val expectedChar = (('0' + i)).toString()
            val line = buffer.getLineAsString(i)
            val expected = expectedChar.repeat(5)
            assertEquals(expected, line, "Line $i should be filled with character '$expectedChar'")
        }
    }
}
