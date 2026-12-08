#include <libbip.h>

enum {
    // On the 1.1.2.05 base, screen 8/18 dispatches the side button's long press.
    SCREEN_ID = 8,
    SCREEN_SUB_ID = 18,
    DISPLAY_STAY_OPEN_WITH_BACKLIGHT_TIMEOUT = 0x08 | 0x02,
    BACKLIGHT_TIMEOUT_MS = 8000,
    EXIT_DELAY_MS = 100,
    BUTTON_LEFT = 10,
    BUTTON_TOP = 43,
    BUTTON_RIGHT = VIDEO_X - 11,
    BUTTON_BOTTOM = 137,
};

static void show_screen(void *previous);
static void wake_screen(void);
static void request_exit(void *ignored);
static void finish_exit(void);
static int handle_gesture(void *event);
static Elf_proc_ *active_process;
static _Bool exit_requested;

#if __SIZEOF_POINTER__ == 4
_Static_assert(__builtin_offsetof(struct regmenu_, long_key_press) == 28,
               "BipOS 1.1.2.05 long-press callback offset");
#endif

int main(void *process, char **args)
{
    (void) args;
    active_process = process;
    show_screen(process);
    return 0;
}

static struct regmenu_ menu = {
    .curr_scr = SCREEN_ID,
    .swipe_scr = SCREEN_SUB_ID,
    .dispatch_func = handle_gesture,
    .key_press = wake_screen,
    .scr_job_func = finish_exit,
    .show_menu_func = show_screen,
    .long_key_press = request_exit,
};

static void draw_screen(const char *status)
{
    const int center = VIDEO_X / 2;

    set_bg_color(COLOR_BLACK);
    fill_screen_bg();
    load_font();
    set_fg_color(COLOR_WHITE);
    text_out_center("PADEL", center, 12);
    draw_rect(BUTTON_LEFT, BUTTON_TOP, BUTTON_RIGHT, BUTTON_BOTTOM);
    set_fg_color(COLOR_AQUA);

    // Draw the arrow directly so it works with any installed font.
    for (int row = 0; row < 17; row++) {
        draw_horizontal_line(55 + row, center - row, center + row);
    }
    draw_filled_rect(center - 4, 71, center + 4, 94);
    text_out_center("OUR POINT", center, 105);

    set_fg_color(COLOR_WHITE);
    text_out_center(status, center, 151);
    repaint_screen();
}

static void show_screen(void *previous)
{
    (void) previous;
    exit_requested = 0;
    reg_menu(&menu, 0);
    set_display_state_value(DISPLAY_STAY_OPEN_WITH_BACKLIGHT_TIMEOUT, 1);
    draw_screen("Tap to test");
}

static void wake_screen(void)
{
    set_backlight_state(1);
    set_close_timer(BACKLIGHT_TIMEOUT_MS);
}

static void request_exit(void *ignored)
{
    (void) ignored;
    if (!exit_requested) {
        exit_requested = 1;
        // Let the input handler return before changing the screen or freeing the ELF.
        set_update_period(1, EXIT_DELAY_MS);
    }
}

static void finish_exit(void)
{
    if (!exit_requested) {
        return;
    }

    set_display_state_value(DISPLAY_STAY_OPEN_WITH_BACKLIGHT_TIMEOUT, 0);
    if (active_process) {
        active_process->ret_f = show_watchface;
        active_process->ret_param0 = 0;
        // The loader frees the ELF and returns straight to the firmware timer.
        elf_finish(show_screen);
        return;
    }
    show_watchface();
}

static int handle_gesture(void *event)
{
    const struct gesture_ *gesture = event;
    if (!gesture || exit_requested) {
        return 0;
    }
    if (gesture->gesture == GESTURE_SWIPE_RIGHT) {
        request_exit(NULL);
        return 0;
    }
    if (gesture->gesture != GESTURE_CLICK ||
        gesture->touch_pos_x < BUTTON_LEFT || gesture->touch_pos_x > BUTTON_RIGHT ||
        gesture->touch_pos_y < BUTTON_TOP || gesture->touch_pos_y > BUTTON_BOTTOM) {
        return 0;
    }

    if (!IS_BT_CONNECTED) {
        draw_screen("No Bluetooth");
        return 0;
    }

    send_host_app_msg(CMD_BUTTON_PRESSED);
    draw_screen("Check phone");
    return 0;
}
