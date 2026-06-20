-- =======================================
-- Columns 3 (Sega Genesis) - Floor pushing bruteforcer
-- Assumed setup:
-- - Emulator: BizHawk 2.11
-- - ROM: Columns 3 - Revenge of Columns (U) [!].bin
-- =======================================

local startFrame = emu.framecount()
local maxLookahead = 400
local validationTime = 100 -- Frames to wait to verify it doesn't get cleared

-- Addresses storing cell value in row 6 of the opponent's game field 
-- Warning: these addresses are different for each new opponent!
-- Search for such a pattern in Hex editor, assuming only column 0 is filled with jewels:
-- 0000000000000000000000FF00FF00FF00FF00FF00FF00FF00FF00FF00FF
-- Delete 4 zeros per each neighbouring filled column (1 -> 5)
local addresses = {
    0x16D0, 0x16D2, 0x16D4,
    0x16D6, 0x16D8, 0x16DA
}

memory.usememorydomain("68K RAM")

-- Check addresses: returns true if AT LEAST ONE cell is occupied
local function checkRowAddresses()
    for _, addr in ipairs(addresses) do
        if memory.read_u16_be(addr) ~= 0 then
            return true
        end
    end
    return false
end

local frame = startFrame

while true do
    console.log("Trying frame: " .. frame)

    -- Save original state of C button
    local original = movie.getinput(frame)["P1 C"]

    -- Press C
    tastudio.submitinputchange(frame, "P1 C", true)
    -- flush the queue
    tastudio.applyinputchanges()

    -- Go to frame
    tastudio.setplayback(frame)

    local found = false
    local isValidHit = false

    for i = 1, maxLookahead do
        emu.frameadvance()

        if checkRowAddresses() then
            found = true
            isValidHit = true -- Assume it's valid until proven otherwise
            
            -- Validation phase: check the next 100 frames
            for v = 1, validationTime do
                emu.frameadvance()
                
                -- If all monitored addresses become 0 again, it was a row clear
                if not checkRowAddresses() then
                    isValidHit = false
                    break -- Fails validation, stop checking these 100 frames
                end
            end
            
            -- We've resolved this lookahead (either a valid hit or a false positive)
            break 
        end
    end

    if found and isValidHit then
        console.log("Found it! Piece stuck for 100 frames.")
        client.pause()
        break
    else
        -- Restore original C state
        tastudio.submitinputchange(frame, "P1 C", original or false)
        -- Good practice to flush the queue after reverting so the next loop starts clean
        tastudio.applyinputchanges() 
    end

    frame = frame + 1
end