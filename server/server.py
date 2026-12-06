"""Сервер для Phone Gamepad: принимает данные с телефона и эмулирует геймпад Xbox 360."""
import socket

import vgamepad as vg

PORT = 5005
B = vg.XUSB_BUTTON
BUTTONS = {
    0: B.XUSB_GAMEPAD_A, 1: B.XUSB_GAMEPAD_B, 2: B.XUSB_GAMEPAD_X, 3: B.XUSB_GAMEPAD_Y,
    4: B.XUSB_GAMEPAD_LEFT_SHOULDER, 5: B.XUSB_GAMEPAD_RIGHT_SHOULDER,
    6: B.XUSB_GAMEPAD_BACK, 7: B.XUSB_GAMEPAD_START,
    10: B.XUSB_GAMEPAD_DPAD_UP, 11: B.XUSB_GAMEPAD_DPAD_DOWN,
    12: B.XUSB_GAMEPAD_DPAD_LEFT, 13: B.XUSB_GAMEPAD_DPAD_RIGHT,
}


def local_ip():
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("8.8.8.8", 80))  # пакет не отправляется, нужен только выбор интерфейса
        ip = s.getsockname()[0]
        s.close()
        return ip
    except OSError:
        return "неизвестен"


def apply(pad, prev, line):
    try:
        lx, ly, rx, ry, mask = map(int, line.split())
    except ValueError:
        return prev
    for bit, code in BUTTONS.items():
        now, was = (mask >> bit) & 1, (prev >> bit) & 1
        if now and not was:
            pad.press_button(button=code)
        elif was and not now:
            pad.release_button(button=code)
    pad.left_trigger(value=255 if mask & (1 << 8) else 0)
    pad.right_trigger(value=255 if mask & (1 << 9) else 0)
    pad.left_joystick_float(x_value_float=lx / 1000, y_value_float=ly / 1000)
    pad.right_joystick_float(x_value_float=rx / 1000, y_value_float=ry / 1000)
    pad.update()
    return mask


def main():
    pad = vg.VX360Gamepad()
    srv = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    srv.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    srv.bind(("0.0.0.0", PORT))
    srv.listen(1)
    print(f"Phone Gamepad сервер запущен.\nIP для Wi-Fi: {local_ip()}   порт: {PORT}")
    print("Для USB: запустите usb.bat и введите в приложении 127.0.0.1")
    while True:
        conn, addr = srv.accept()
        conn.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
        print("Подключился:", addr[0])
        buf, prev = b"", 0
        try:
            while True:
                data = conn.recv(4096)
                if not data:
                    break
                buf += data
                if b"\n" in buf:
                    parts = buf.split(b"\n")
                    buf = parts[-1]
                    for l in reversed(parts[:-1]):  # берём самое свежее состояние
                        if l.strip():
                            prev = apply(pad, prev, l.decode(errors="ignore"))
                            break
        except OSError:
            pass
        finally:
            pad.reset()
            pad.update()
            conn.close()
            print("Отключился")


if __name__ == "__main__":
    main()
