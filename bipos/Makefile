CROSS_COMPILE ?= arm-none-eabi-
LIBBIP_DIR ?= vendor/libbip
BUILD_DIR ?= build

ELF := $(BUILD_DIR)/padel_bip.elf
ARCH_FLAGS := -mcpu=cortex-m4 -mfpu=fpv4-sp-d16 -mfloat-abi=hard -mthumb

.PHONY: all clean

all: $(ELF)

$(BUILD_DIR):
	mkdir -p "$@"

$(BUILD_DIR)/padel_bip.o: padel_bip.c $(LIBBIP_DIR)/libbip.h | $(BUILD_DIR)
	$(CROSS_COMPILE)gcc $(ARCH_FLAGS) -std=gnu11 -ffreestanding -fpic -Os \
		-Wall -Wextra -Werror -ffunction-sections -fdata-sections \
		-isystem "$(LIBBIP_DIR)" -c "$<" -o "$@"

$(ELF): $(BUILD_DIR)/padel_bip.o $(LIBBIP_DIR)/lib/libbip.a
	$(CROSS_COMPILE)ld -EL -N -pie --no-dynamic-linker --gc-sections --entry=main \
		-o "$(BUILD_DIR)/padel_bip.unlabelled.elf" $^
	printf '%s' 'padel_bip' > "$(BUILD_DIR)/name.txt"
	printf '%s' 'Padel v5' > "$(BUILD_DIR)/label.txt"
	$(CROSS_COMPILE)objcopy --add-section .elf.name="$(BUILD_DIR)/name.txt" \
		--add-section .elf.label="$(BUILD_DIR)/label.txt" \
		"$(BUILD_DIR)/padel_bip.unlabelled.elf" "$@"

clean:
	rm -f "$(ELF)" "$(BUILD_DIR)/padel_bip.o" "$(BUILD_DIR)/padel_bip.unlabelled.elf" \
		"$(BUILD_DIR)/name.txt" "$(BUILD_DIR)/label.txt"
