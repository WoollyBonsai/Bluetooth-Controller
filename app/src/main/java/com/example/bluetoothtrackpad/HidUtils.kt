package com.example.bluetoothtrackpad

object HidUtils {
    const val MOUSE_REPORT_ID: Byte = 1
    const val KEYBOARD_REPORT_ID: Byte = 2
    const val CONSUMER_REPORT_ID: Byte = 3
    const val GAMEPAD_REPORT_ID: Byte = 4
    const val XINPUT_REPORT_ID: Byte = 5
    const val XINPUT_GUIDE_REPORT_ID: Byte = 6

    val COMPOSITE_HID_DESCRIPTOR = byteArrayOf(
        
        // bhai yeh mouse ka basic setup hai (ID 1)
        0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop)
        0x09.toByte(), 0x02.toByte(), // Usage (Mouse)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), MOUSE_REPORT_ID, // Report ID (1)
        0x09.toByte(), 0x01.toByte(), //   Usage (Pointer)
        0xA1.toByte(), 0x00.toByte(), //   Collection (Physical)
        
        // mouse ke left right aur middle button idhar declare kiye hain
        0x05.toByte(), 0x09.toByte(), //     Usage Page (Buttons)
        0x19.toByte(), 0x01.toByte(), //     Usage Minimum (Button 1)
        0x29.toByte(), 0x03.toByte(), //     Usage Maximum (Button 3)
        0x15.toByte(), 0x00.toByte(), //     Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(), //     Logical Maximum (1)
        0x95.toByte(), 0x03.toByte(), //     Report Count (3)
        0x75.toByte(), 0x01.toByte(), //     Report Size (1)
        0x81.toByte(), 0x02.toByte(), //     Input (Data, Variable, Absolute)
        
        // alignment ke liye thoda padding chipka diya
        0x95.toByte(), 0x01.toByte(), //     Report Count (1)
        0x75.toByte(), 0x05.toByte(), //     Report Size (5)
        0x81.toByte(), 0x03.toByte(), //     Input (Constant)
        
        // cursor ko move karne ka aur scroll ghumane ka config
        0x05.toByte(), 0x01.toByte(), //     Usage Page (Generic Desktop)
        0x09.toByte(), 0x30.toByte(), //     Usage (X)
        0x09.toByte(), 0x31.toByte(), //     Usage (Y)
        0x09.toByte(), 0x38.toByte(), //     Usage (Wheel)
        0x15.toByte(), 0x81.toByte(), //     Logical Minimum (-127)
        0x25.toByte(), 0x7f.toByte(), //     Logical Maximum (127)
        0x75.toByte(), 0x08.toByte(), //     Report Size (8)
        0x95.toByte(), 0x03.toByte(), //     Report Count (3)
        0x81.toByte(), 0x06.toByte(), //     Input (Data, Variable, Relative)
        0xC0.toByte(), //   End Collection
        0xC0.toByte(), // End Collection

        // yaha se keyboard ka scene chalu hota hai (ID 2)
        0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop)
        0x09.toByte(), 0x06.toByte(), // Usage (Keyboard)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), KEYBOARD_REPORT_ID, // Report ID (2)
        
        // shift, ctrl jese khaas modifier buttons ke liye 8 bits set kiye
        0x05.toByte(), 0x07.toByte(), //   Usage Page (Key Codes)
        0x19.toByte(), 0xE0.toByte(), //   Usage Minimum (224) - Left Control
        0x29.toByte(), 0xE7.toByte(), //   Usage Maximum (231) - Right GUI
        0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(), //   Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(), //   Report Size (1)
        0x95.toByte(), 0x08.toByte(), //   Report Count (8)
        0x81.toByte(), 0x02.toByte(), //   Input (Data, Variable, Absolute)
        
        // ek aaltu byte windows wagera ko satisfy karne ke liye
        0x95.toByte(), 0x01.toByte(), //   Report Count (1)
        0x75.toByte(), 0x08.toByte(), //   Report Size (8)
        0x81.toByte(), 0x03.toByte(), //   Input (Constant)
        
        // ek saath 6 keys dabane ka support dene ka array hai
        0x95.toByte(), 0x06.toByte(), //   Report Count (6)
        0x75.toByte(), 0x08.toByte(), //   Report Size (8)
        0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
        0x25.toByte(), 0x65.toByte(), //   Logical Maximum (101)
        0x05.toByte(), 0x07.toByte(), //   Usage Page (Key Codes)
        0x19.toByte(), 0x00.toByte(), //   Usage Minimum (0)
        0x29.toByte(), 0x65.toByte(), //   Usage Maximum (101)
        0x81.toByte(), 0x00.toByte(), //   Input (Data, Array)
        0xC0.toByte(), // End Collection

        // media control (play pause volume wagera) ka chhota sa code (ID 3)
        0x05.toByte(), 0x0C.toByte(), // Usage Page (Consumer)
        0x09.toByte(), 0x01.toByte(), // Usage (Consumer Control)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), CONSUMER_REPORT_ID, // Report ID (3)
        0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
        0x26.toByte(), 0xFF.toByte(), 0x03.toByte(), //   Logical Maximum (1023)
        0x19.toByte(), 0x00.toByte(), //   Usage Minimum (0)
        0x2A.toByte(), 0xFF.toByte(), 0x03.toByte(), //   Usage Maximum (1023)
        0x75.toByte(), 0x10.toByte(), //   Report Size (16)
        0x95.toByte(), 0x01.toByte(), //   Report Count (1)
        0x81.toByte(), 0x00.toByte(), //   Input (Data, Array)
        0xC0.toByte(), // End Collection

        // ==========================================
        // GAMEPAD SETUP (ID 5) - WINDOWS & LINUX COMPLIANT
        // ==========================================
        0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop)
        0x09.toByte(), 0x05.toByte(), // Usage (Gamepad)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), XINPUT_REPORT_ID, // Report ID (5)

        // 16 Gamepad Buttons (A, B, X, Y, LB, RB, View, Menu, Guide, L3, R3, etc.) - 2 Bytes
        0x05.toByte(), 0x09.toByte(), //   Usage Page (Button)
        0x19.toByte(), 0x01.toByte(), //   Usage Minimum (Button 1)
        0x29.toByte(), 0x10.toByte(), //   Usage Maximum (Button 16)
        0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(), //   Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(), //   Report Size (1 bit per button)
        0x95.toByte(), 0x10.toByte(), //   Report Count (16 buttons)
        0x81.toByte(), 0x02.toByte(), //   Input (Data, Variable, Absolute)

        // D-Pad / Hat Switch (8 directions: 0=Up, 1=Up-Right, ..., 7=Up-Left, 8=Center) - 1 Byte (4 bits + 4 padding)
        0x05.toByte(), 0x01.toByte(), //   Usage Page (Generic Desktop)
        0x09.toByte(), 0x39.toByte(), //   Usage (Hat Switch)
        0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
        0x25.toByte(), 0x07.toByte(), //   Logical Maximum (7)
        0x35.toByte(), 0x00.toByte(), //   Physical Minimum (0 deg)
        0x46.toByte(), 0x3B.toByte(), 0x01.toByte(), // Physical Maximum (315 deg)
        0x65.toByte(), 0x14.toByte(), //   Unit (Degrees)
        0x75.toByte(), 0x04.toByte(), //   Report Size (4 bits)
        0x95.toByte(), 0x01.toByte(), //   Report Count (1)
        0x81.toByte(), 0x42.toByte(), //   Input (Data, Variable, Absolute, Null State)
        0x75.toByte(), 0x04.toByte(), //   Report Size (4 bits padding)
        0x95.toByte(), 0x01.toByte(), //   Report Count (1)
        0x81.toByte(), 0x03.toByte(), //   Input (Constant, padding to round up to full byte)

        // Left Analog Stick (X, Y) - 2 Bytes (0-255, 128 center)
        0x05.toByte(), 0x01.toByte(), //   Usage Page (Generic Desktop)
        0x09.toByte(), 0x30.toByte(), //   Usage (X - Left Stick Horizontal)
        0x09.toByte(), 0x31.toByte(), //   Usage (Y - Left Stick Vertical)
        0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
        0x26.toByte(), 0xFF.toByte(), 0x00.toByte(), // Logical Maximum (255)
        0x75.toByte(), 0x08.toByte(), //   Report Size (8 bits)
        0x95.toByte(), 0x02.toByte(), //   Report Count (2 axes: X and Y)
        0x81.toByte(), 0x02.toByte(), //   Input (Data, Variable, Absolute)

        // Analog Triggers (Simulation Controls: Brake for LT, Accelerator for RT) - 2 Bytes (0-255)
        0x05.toByte(), 0x02.toByte(), //   Usage Page (Simulation Controls)
        0x09.toByte(), 0xC5.toByte(), //   Usage (Brake - Left Trigger / LT)
        0x09.toByte(), 0xC4.toByte(), //   Usage (Accelerator - Right Trigger / RT)
        0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
        0x26.toByte(), 0xFF.toByte(), 0x00.toByte(), // Logical Maximum (255)
        0x75.toByte(), 0x08.toByte(), //   Report Size (8 bits)
        0x95.toByte(), 0x02.toByte(), //   Report Count (2 triggers: LT and RT)
        0x81.toByte(), 0x02.toByte(), //   Input (Data, Variable, Absolute)

        // Right Analog Stick (Z, Rz) - 2 Bytes (0-255, 128 center)
        0x05.toByte(), 0x01.toByte(), //   Usage Page (Generic Desktop)
        0x09.toByte(), 0x32.toByte(), //   Usage (Z - Right Stick Horizontal)
        0x09.toByte(), 0x35.toByte(), //   Usage (Rz - Right Stick Vertical)
        0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
        0x26.toByte(), 0xFF.toByte(), 0x00.toByte(), // Logical Maximum (255)
        0x75.toByte(), 0x08.toByte(), //   Report Size (8 bits)
        0x95.toByte(), 0x02.toByte(), //   Report Count (2 axes: Z and Rz)
        0x81.toByte(), 0x02.toByte(), //   Input (Data, Variable, Absolute)

        0xC0.toByte() // End Collection (Gamepad)
    )


    // bas shift kaam kar jaye uske liye mask rakha hai
    const val MOD_NONE: Byte = 0x00
    const val MOD_LEFT_SHIFT: Byte = 0x02

    fun charToHid(char: Char): Pair<Byte, Byte>? {
        val c = char.lowercaseChar()
        val isShift = char.isUpperCase() || char in "!@#$%^&*()_+{}|:\"<>?~"

        val modifier = if (isShift) MOD_LEFT_SHIFT else MOD_NONE
        
        val keycode: Byte = when (c) {
            in 'a'..'z' -> (c - 'a' + 0x04).toByte()
            '1', '!' -> 0x1E
            '2', '@' -> 0x1F
            '3', '#' -> 0x20
            '4', '$' -> 0x21
            '5', '%' -> 0x22
            '6', '^' -> 0x23
            '7', '&' -> 0x24
            '8', '*' -> 0x25
            '9', '(' -> 0x26
            '0', ')' -> 0x27
            '\n' -> 0x28 // enter
            '\b' -> 0x2A // backspace
            '\t' -> 0x2B // tab
            ' ' -> 0x2C  // space
            '-', '_' -> 0x2D
            '=', '+' -> 0x2E
            '[', '{' -> 0x2F
            ']', '}' -> 0x30
            '\\', '|' -> 0x31
            ';', ':' -> 0x33
            '\'', '"' -> 0x34
            '`', '~' -> 0x35
            ',', '<' -> 0x36
            '.', '>' -> 0x37
            '/', '?' -> 0x38
            else -> return null
        }
        return Pair(modifier, keycode)
    }
}
