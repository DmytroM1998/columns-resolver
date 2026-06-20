-- =======================================
-- Columns (Sega Genesis) - Resolved sequence putter
-- Assumed setup:
-- - Emulator: BizHawk 2.11
-- - ROM: Columns (REV 01) (JU) [!].bin
-- =======================================

-- ========================
-- USER DATA (paste here)
-- ========================
local dataText = [[
Stack: RRY, Swaps: 1, Column: 4
Stack: PRR, Swaps: 2, Column: 0
Stack: BOO, Swaps: 1, Column: 1
Stack: YBY, Swaps: 2, Column: 3, Combo: (3 + 3) = 6
Stack: BPG, Swaps: 2, Column: 2
Stack: RPO, Swaps: 1, Column: 0
Stack: YBP, Swaps: 1, Column: 0, Combo: (3 + 3) + (3 + 3 + 3) + (3 + 4 + 3) = 63
Stack: GGR, Swaps: 1, Column: 0
Stack: YGO, Swaps: 0, Column: 4
Stack: RBG, Swaps: 0, Column: 1
Stack: OBB, Swaps: 0, Column: 4
Stack: ORY, Swaps: 1, Column: 3
Stack: ROB, Swaps: 2, Column: 2, Combo: 4 + (4 + 3 + 3) = 30
Stack: BGY, Swaps: 0, Column: 2
Stack: OOB, Swaps: 1, Column: 5
Stack: RBB, Swaps: 0, Column: 3, Combo: (3 + 3 + 3) + (3 + 3 + 3) = 30
Stack: BYR, Swaps: 2, Column: 1
Stack: OPO, Swaps: 2, Column: 4
Stack: ROR, Swaps: 2, Column: 2
Stack: PRO, Swaps: 0, Column: 3, Combo: (4 + 3 + 3) + (3 + 3 + 3) + (3 + 3) = 55
Stack: BBR, Swaps: 0, Column: 0
Stack: RGB, Swaps: 0, Column: 1
Stack: GRY, Swaps: 0, Column: 0
Stack: RGR, Swaps: 2, Column: 2, Combo: (3 + 3 + 3) = 9
Stack: PBB, Swaps: 0, Column: 2
Stack: RYO, Swaps: 1, Column: 2
Stack: BRB, Swaps: 1, Column: 2
Stack: RBP, Swaps: 2, Column: 5
Stack: GBR, Swaps: 0, Column: 1
Stack: OPY, Swaps: 0, Column: 4
Stack: BRR, Swaps: 0, Column: 1
Stack: GBO, Swaps: 2, Column: 4
Stack: GBP, Swaps: 1, Column: 5
Stack: RBG, Swaps: 0, Column: 4
Stack: RBR, Swaps: 0, Column: 3
Stack: GOB, Swaps: 0, Column: 4
Stack: BYB, Swaps: 0, Column: 3
Stack: BRO, Swaps: 2, Column: 3, Combo: 3 + (3 + 3) + 3 + 3 + 3 + 3 + (3 + 3) + (3 + 3 + 4) + 3 = 270
Stack: OGO, Swaps: 1, Column: 4
Stack: RRB, Swaps: 2, Column: 0
Stack: GYY, Swaps: 2, Column: 0
Stack: GRR, Swaps: 0, Column: 4
Stack: RRB, Swaps: 2, Column: 1
Stack: BRP, Swaps: 2, Column: 2
Stack: GOO, Swaps: 1, Column: 5
Stack: ROP, Swaps: 1, Column: 5
Stack: RGB, Swaps: 1, Column: 5
Stack: RBO, Swaps: 1, Column: 4
Stack: PPB, Swaps: 0, Column: 2
Stack: GRB, Swaps: 1, Column: 3
Stack: RBG, Swaps: 1, Column: 3
Stack: BYY, Swaps: 1, Column: 3
Stack: BRP, Swaps: 0, Column: 3, Combo: 3 + (3 + 3) + 3 + 3 + 3 + 3 + 3 + 3 + (3 + 3) + (3 + 3) = 291
Stack: RBB, Swaps: 0, Column: 0
Stack: RPR, Swaps: 0, Column: 4
Stack: GRB, Swaps: 2, Column: 1
Stack: BRR, Swaps: 2, Column: 4
Stack: PBP, Swaps: 0, Column: 3
Stack: YRB, Swaps: 1, Column: 1
Stack: RBR, Swaps: 1, Column: 3
Stack: RYB, Swaps: 2, Column: 5
Stack: BPP, Swaps: 0, Column: 5
Stack: GBR, Swaps: 1, Column: 2
Stack: OBR, Swaps: 2, Column: 2
Stack: YGR, Swaps: 0, Column: 2
Stack: RBY, Swaps: 0, Column: 5, Combo: 3 + 3 + 3 + 3 + 3 + (3 + 3) + (3 + 3) + 3 + 3 = 221
Stack: POG, Swaps: 2, Column: 0
Stack: RRB, Swaps: 2, Column: 2
Stack: BRR, Swaps: 0, Column: 3
Stack: GOO, Swaps: 1, Column: 1
Stack: GYY, Swaps: 0, Column: 0
Stack: GGB, Swaps: 2, Column: 1
Stack: BBY, Swaps: 0, Column: 4
Stack: BOR, Swaps: 2, Column: 1
Stack: BRB, Swaps: 2, Column: 2
Stack: RPB, Swaps: 2, Column: 3, Combo: 3 + 3 + 3 + (3 + 3) + (3 + 3) + (3 + 3 + 3) + 3 + (3 + 3) = 247
Stack: RGG, Swaps: 2, Column: 5
Stack: BYB, Swaps: 2, Column: 4
Stack: PRG, Swaps: 2, Column: 1
Stack: PBR, Swaps: 0, Column: 2
Stack: GBG, Swaps: 2, Column: 4
Stack: PBB, Swaps: 2, Column: 1
Stack: BYR, Swaps: 1, Column: 1
Stack: RPB, Swaps: 0, Column: 2
Stack: BOO, Swaps: 0, Column: 5
Stack: OOB, Swaps: 0, Column: 4
Stack: BOB, Swaps: 0, Column: 3
Stack: RGY, Swaps: 2, Column: 3, Combo: 3 + 3 + (3 + 3) + (3 + 3) + (3 + 3 + 3) + (3 + 3) + 3 + (3 + 3) = 254
Stack: YRB, Swaps: 1, Column: 2
Stack: BGB, Swaps: 0, Column: 2
Stack: PRR, Swaps: 0, Column: 4
Stack: ORO, Swaps: 0, Column: 4
Stack: GYY, Swaps: 0, Column: 1
Stack: RGB, Swaps: 2, Column: 5
Stack: YBO, Swaps: 1, Column: 4
Stack: OYG, Swaps: 1, Column: 2
Stack: BBG, Swaps: 0, Column: 3
Stack: BYR, Swaps: 1, Column: 3
Stack: GRR, Swaps: 0, Column: 3
Stack: BRR, Swaps: 1, Column: 3, Combo: 3 + 3 + 3 + 3 + 3 + 3 + (3 + 3 + 3) + 3 + 3 + 4 = 267
]]

-- ========================
-- PARSE DATA
-- ========================
local stacks = {}

for line in dataText:gmatch("[^\r\n]+") do
	local name = line:match("Stack:%s*(%w+)")
    local swaps = tonumber(line:match("Swaps:%s*(%d+)"))
    local column = tonumber(line:match("Column:%s*(%d+)"))

    if swaps and column then
        table.insert(stacks, {
			name = name,
            swaps = swaps,
            column = column
        })
    end
end

-- ========================
-- MEMORY SETUP
-- ========================
memory.usememorydomain("68K RAM")

local function readStackYpos()
    return memory.read_u8(0x8839)
end

local function readStackXpos()
    return memory.read_u8(0xC87C)
end

local function readStackTop()
    return memory.read_u8(0x882F)
end

local function readStackMiddle()
    return memory.read_u8(0x8830)
end

local function readStackBottom()
    return memory.read_u8(0x8831)
end

-- For Stack placement optimization logic
local function readLevel()
    return memory.read_u16_be(0xC82E)
end



-- ========================
-- INPUT HELPERS
-- ========================
function clearFrameInput(frame)
	local frameInputToEmpty = {}
	frameInputToEmpty["P1 Down"] = false
	frameInputToEmpty["P1 Left"] = false
	frameInputToEmpty["P1 Right"] = false
	frameInputToEmpty["P1 B"] = false
	frameInputToEmpty["P1 A"] = false
	submitAndApplyFrameInput(frame, frameInputToEmpty)
end

function submitAndApplyFrameInput(frame, input)
	for button, isPressed in pairs(input) do
        tastudio.submitinputchange(frame, button, isPressed)
    end
	tastudio.applyinputchanges()
end

-- ========================
-- MAIN LOGIC
-- ========================

local startFrame = emu.framecount()
local currentStack = 1
local startingColumnPos = 3

while currentStack <= #stacks do
    local stack = stacks[currentStack]

    console.log(string.format(
        "Stack %s (%d): swaps=%d, column=%d",
        stack.name, currentStack, stack.swaps, stack.column
    ))

    -- Wait for the PREVIOUS stack's waiting period to end and the new stack to spawn
    while readStackTop() == 0 do
        clearFrameInput(emu.framecount())
        emu.frameadvance()
    end

    -- Create a savestate exactly as the stack begins to move so we can backtrack
    -- savestate.save("stack_bruteforce.State")

    local isStackCycleActive = true
    local attemptDownFrames = 0
    local maxBruteforceFrames = 40 -- Failsafe limit
    local success = false

    -- Bruteforce loop
    while not success and attemptDownFrames <= maxBruteforceFrames do
        -- Reset to the start of the drop for this attempt
        -- savestate.load("stack_bruteforce.State")
        
        isStackCycleActive = true
        local framesSinceDrop = 0
        local swapsDone = 0
		local shiftsDone = 0
        local prevY = -1

        -- Stack movement loop
        while isStackCycleActive do
            local frame = emu.framecount()
            local y = readStackYpos()
            local x = readStackXpos()
            local top = readStackTop()
            local middle = readStackMiddle()
            local bottom = readStackBottom()

            local input = {}
            clearFrameInput(frame)

            -- While the stack is moving
            if top ~= 0 and middle ~= 0 and bottom ~= 0 then
                
                -- Placement Confirmation check
                local needsPlacementConfirmation = (framesSinceDrop > 0 and y == prevY and y ~= 0 and x == stack.column)
                
                -- Check if Down should be pressed (either for confirmation or brute-force speed)
                if needsPlacementConfirmation or (readLevel() >= 16 and framesSinceDrop < attemptDownFrames and x == stack.column) then
                    -- Apply Down to the PREVIOUS frame as requested
                    tastudio.submitinputchange(frame - 1, "P1 Down", true)
					tastudio.submitinputchange(frame, "P1 Down", true)
                    tastudio.applyinputchanges()
                    -- applyinputchanges jumps the emulator to frame - 1, 
                    -- so we advance to get back to the current evaluation frame
                    emu.frameadvance() 
					emu.frameadvance() 
                end
                
                local frameInput = joypad.getwithmovie()

                -- Swap the stack in the fastest way (like, "A,B")
                if swapsDone < stack.swaps then
                    local isApressed = frameInput["P1 A"]
                    local isBpressed = frameInput["P1 B"]
                    if isApressed ~= true then
                        input["P1 A"] = true
                        swapsDone = swapsDone + 1
                    elseif isBpressed ~= true then
                        input["P1 B"] = true
                        swapsDone = swapsDone + 1
                    end
                end

                -- Move the stack left/right across a frame
                if x ~= stack.column then
                    local isLpressed = frameInput["P1 Left"]
                    local isRpressed = frameInput["P1 Right"]
                    if isLpressed ~= true and isRpressed ~= true then
                        if x < stack.column then
                            input["P1 Right"] = true
							shiftsDone = shiftsDone + 1
                        elseif x > stack.column then
                            input["P1 Left"] = true
							shiftsDone = shiftsDone + 1
                        end
                    end
					if (shiftsDone > 3) then
						console.log("Failed to shift a stack to the required column! Check the provided stack")
						client.pause()
					end
                end
            end

            -- Apply standard inputs (Swaps/Horizontal) to the current frame
            submitAndApplyFrameInput(frame, input)
            emu.frameadvance()

            framesSinceDrop = framesSinceDrop + 1
            prevY = y

            -- Check if stack is placed
            local newY = readStackYpos()
            local newTop = readStackTop()
            local newBottom = readStackBottom()

            if y ~= newY and top ~= newTop and bottom ~= newBottom then
                -- Stack cycle over, validate placement
                if x == stack.column and swapsDone >= stack.swaps then
                    success = true
                    console.log(string.format("  -> Success! Placed using %d initial 'Down' frames.", attemptDownFrames))
                end
                isStackCycleActive = false
            end
        end

        -- If it failed, increment the amount of 'Down' frames we try at the start
        if not success then
            attemptDownFrames = attemptDownFrames + 1
        end
    end

    if not success then
        console.log("CRITICAL: Failed to place stack even after brute-forcing all Down frames. Halting.")
        client.pause()
        break
    end

    currentStack = currentStack + 1
end


-- Done
local endFrame = emu.framecount()

console.log(string.format(
    "Stacks put successfully. Check the input in range of %d - %d!",
    startFrame, endFrame
))

client.pause()