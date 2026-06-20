-- =======================================
-- Columns 3 (Sega Genesis) - Resolved sequence putter
-- Assumed setup:
-- - Emulator: BizHawk 2.11
-- - ROM: Columns 3 - Revenge of Columns (U) [!].bin
-- =======================================

-- ========================
-- USER DATA (paste here)
-- ========================
local dataText = [[
Stack: RBP, Swaps: 0, Column: 2
Stack: YBR, Swaps: 1, Column: 3
Stack: GPP, Swaps: 2, Column: 2
Stack: PYG, Swaps: 1, Column: 1
Stack: GYB, Swaps: 1, Column: 2
Stack: OBY, Swaps: 1, Column: 4
Stack: ROO, Swaps: 1, Column: 4, Combo: 3 + 3 + 3 = 21
Stack: GPR, Swaps: 1, Column: 3, Combo: 3 + (3 + 3) + 4 = 30
]]

-- ========================
-- PARSE DATA
-- ========================
local stacks = {}

for line in dataText:gmatch("[^\r\n]+") do
    local swaps = tonumber(line:match("Swaps:%s*(%d+)"))
    local column = tonumber(line:match("Column:%s*(%d+)"))

    if swaps and column then
        table.insert(stacks, {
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
    return memory.read_u8(0x1103)
end

local function readStackXpos()
    return memory.read_u8(0x1043)
end

local function readNextStackTimer()
    return memory.read_s8(0x1055)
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
	frameInputToEmpty["P1 C"] = false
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

while currentStack <= #stacks do
    local stack = stacks[currentStack]

    console.log(string.format(
        "Stack %d: swaps=%d, column=%d",
        currentStack, stack.swaps, stack.column
    ))

    -- Reset per stack
    local swapsDone = 0
	local frameParityColumnPos = 0

    -- Wait for stack movement start
    while readStackYpos() == 6 and readNextStackTimer() ~= 0 do
        emu.frameadvance()
    end

    -- Stack movement loop
    while true do
        local frame = emu.framecount()
        local y = readStackYpos()
        local x = readStackXpos()
		-- When the stack is put, the timer counts down from 30 to 0,
		-- then becomes 30 again and waits for the next stack to be put.
		-- When it equals 0, the next stack launches.
		local nextStackTimer = readNextStackTimer()

        local input = {}
		clearFrameInput(frame)

        -- While moving
        if nextStackTimer == 0 or y > 6 then 
            input["P1 Down"] = true
			
			local frameInput = joypad.getwithmovie()

            -- Swap the stack frame across a frame (like, "B, ,B")
            if swapsDone < stack.swaps then
				local isBpressed = frameInput["P1 B"]
                if isBpressed ~= true then
                    input["P1 B"] = true
                    swapsDone = swapsDone + 1
                end
            end

            -- Move the stack left/right 
			-- frame across a frame (like, ">, ,>, ,>")
			if x ~= stack.column then
				local isLpressed = frameInput["P1 Left"]
				local isRpressed = frameInput["P1 Right"]
				if isLpressed ~= true and isRpressed ~= true then
					if x < stack.column then
						input["P1 Right"] = true
					elseif x > stack.column then
						input["P1 Left"] = true
					end
				end
			end
        end

        -- Apply input
		submitAndApplyFrameInput(frame, input)

        emu.frameadvance()

        -- Exit the loop when stack lands (AFTER movement)
        if nextStackTimer == 29 and y == 6 then
            break
        end
    end

    currentStack = currentStack + 1
end


-- Done
local endFrame = emu.framecount()

console.log(string.format(
    "Stacks are put successfully. Check the input in range of %d - %d!",
    startFrame, endFrame
))

client.pause()