-- =======================================
-- Columns 3 (Sega Genesis) - Game field autofiller + stack sequence exporter
-- Assumed setup:
-- - Emulator: BizHawk 2.11
-- - ROM: Columns 3 - Revenge of Columns (U) [!].bin
-- =======================================

memory.usememorydomain("68K RAM")

-- Addresses storing cell value in row 8 of the opponent's game field 
-- Warning: these addresses are different for each new opponent!
-- Search for such a pattern in Hex editor, assuming only column 0 is filled with jewels:
-- 0000000000000000000000FF00FF00FF00FF00FF00FF00FF00FF00FF00FF
-- Delete 4 zeros per each neighbouring filled column (1 -> 5)
local colAddresses = {
    [0] = 0x12B0, -- Column 0
    [1] = 0x12B2, -- Column 1
    [2] = 0x12B4, -- Column 2
    [3] = 0x12B6, -- Column 3
    [4] = 0x12B8, -- Column 4
    [5] = 0x12BA  -- Column 5
}

-- BAT 1
-- local colAddresses = {
    -- [0] = 0x16A0, -- Column 0
    -- [1] = 0x16A2, -- Column 1
    -- [2] = 0x16A4, -- Column 2
    -- [3] = 0x16A6, -- Column 3
    -- [4] = 0x16A8, -- Column 4
    -- [5] = 0x16AA  -- Column 5
-- }

-- Exporter: Function to convert value to color letter
local function getColor(val)
    if val == 1 then return "R"
    elseif val == 2 then return "P"
    elseif val == 3 then return "B"
    elseif val == 4 then return "G"
    elseif val == 5 then return "Y"
    elseif val == 6 then return "O"
    else return "?"
    end
end

function clearFrameInput(frame)
	local frameInputToEmpty = {}
	frameInputToEmpty["P1 Down"] = false
	frameInputToEmpty["P1 Left"] = false
	frameInputToEmpty["P1 Right"] = false
	frameInputToEmpty["P1 B"] = false
	frameInputToEmpty["P1 C"] = false
	submitAndApplyFrameInput(frame, frameInputToEmpty)
end

function submitAndApplyFrameInput(frame, input)
	for button, isPressed in pairs(input) do
        tastudio.submitinputchange(frame, button, isPressed)
    end
	tastudio.applyinputchanges()
end

-- Memory read helpers
local function readStackYpos() return memory.read_u8(0x1103) end
local function readStackXpos() return memory.read_u8(0x1043) end
local function readNextStackTimer() return memory.read_s8(0x1055) end

-- Global tracking variables
local startFrame = nil
local stackSequenceRngFrame = nil

-- ============================================================
-- Main Bruteforce Cycle
-- ===============================================================
stackSequenceRngFrame = emu.framecount()

while true do
    console.log("---------------------------------")
    console.log("Starting iteration. Modifying timeline at frame: " .. stackSequenceRngFrame)
    
    -- Explicitly clear inputs on the newly inserted frame just to be safe
    -- clearFrameInput(stackSequenceRngFrame)
    
    -- Rewind playback to the target RNG frame
    tastudio.setplayback(stackSequenceRngFrame)
    
    local targetColumn = 0
    local isIterating = true
    
    -- File and state tracking
    local file = nil
    local lastNextStack = ""
    local startCaptured = false
    
    while isIterating do
        local currFrame = emu.framecount()
        
        -- Read stack pieces
        local top    = memory.read_s8(0x1101)
        local middle = memory.read_s8(0x1121)
        local bottom = memory.read_s8(0x1141)
        local topNext    = memory.read_s8(0x1061)
        local middleNext = memory.read_s8(0x1063)
        local bottomNext = memory.read_s8(0x1065)
        
        local y = readStackYpos()
        local x = readStackXpos()
        local nextStackTimer = readNextStackTimer()
        
        local inputState = joypad.getwithmovie()
        local startPressed = inputState["P1 Start"]
        
        -- Check if we are in the 0,0,0 state (board is empty/resetting)
        if top == 0 and middle == 0 and bottom == 0 then
            
            -- Wait for FIRST Start press in this zero-state to begin the actual round
            if startPressed and not startCaptured then
                startCaptured = true
                
                local filename = string.format("stacks_rng_%d.txt", stackSequenceRngFrame)
                file = io.open(filename, "w")
                console.log("Game started! Recording stacks to " .. filename)
                
                lastNextStack = ""
            end
            
        else
            startCaptured = false
            
            -- ONLY execute logic if the file is active (meaning the new game has started)
            if file ~= nil then
                
                -- A: Exporter Logic
                local line = getColor(bottom) .. getColor(middle) .. getColor(top)
                local nextStackLine = getColor(bottomNext) .. getColor(middleNext) .. getColor(topNext)
                
                if nextStackLine ~= lastNextStack and line ~= nextStackLine then
                    file:write(line .. "\n")
                    file:flush()
                    lastNextStack = nextStackLine
                end
                
                -- B: Putter Logic (Tracking movement and applying input to target column)
                local isMoving = (nextStackTimer == 0 or y > 6) and (top ~= 0)
                
                if isMoving then
                    local input = {}
					-- console.log("isMoving. currFrame = " .. currFrame)
                    clearFrameInput(currFrame)
                    
                    -- Keep dropping the piece down
                    input["P1 Down"] = true 
                    
                    local frameInput = joypad.getwithmovie()
                    
                    if x ~= targetColumn then
                        local isLpressed = frameInput["P1 Left"]
                        local isRpressed = frameInput["P1 Right"]
                        
                        -- Move the stack left/right frame across a frame to match Columns timing
                        if not isLpressed and not isRpressed then
                            if x < targetColumn then
                                input["P1 Right"] = true
                            elseif x > targetColumn then
                                input["P1 Left"] = true
                            end
                        end
                    end
                    
					-- console.log("isMoving. input = " .. input)
                    submitAndApplyFrameInput(currFrame, input)
                end
                
                -- C: Address Monitoring Logic (Shift target column based on memory)
                if targetColumn <= 5 then
                    if memory.read_u16_be(colAddresses[targetColumn]) ~= 0 then
                        console.log("Column " .. targetColumn .. " filled.")
                        targetColumn = targetColumn + 1
                        
                        if targetColumn > 5 then
                            console.log("All columns filled! Ending current iteration.")
                            isIterating = false -- Break to restart cycle
                        end
                    end
                end
                
            end
        end
        
        emu.frameadvance()
    end
    
    if file ~= nil then
        file:close()
    end
    
	-- Insert a blank frame to push the whole input sequence forward
    tastudio.submitinsertframes(stackSequenceRngFrame, 1)
	tastudio.applyinputchanges()
	
    -- Increment the RNG frame by 1. Since we inserted a frame, the next insertion will occur exactly 1 frame later, creating a progressively longer delay block.
    stackSequenceRngFrame = stackSequenceRngFrame + 1
end