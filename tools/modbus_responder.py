#!/usr/bin/env python3
"""Small Modbus TCP responder for local HMI demos.

It serves the default CS879/CS880/CS881 ports expected by the JavaFX app and
implements only the Modbus reads this project uses:

- function 3, holding register offsets 1 and 2
- function 1, coil offsets 3, 4, and 5
"""

import argparse
import asyncio
import math
import random
import struct
import time
from dataclasses import dataclass


REGISTER_SCALE = 1000


@dataclass(frozen=True)
class MachineProfile:
    name: str
    port: int
    velocity_range: tuple[float, float]
    temperature_range: tuple[float, float]


DEFAULT_PROFILES = (
    MachineProfile("CS879", 1502, (30.0, 47.0), (58.0, 71.0)),
    MachineProfile("CS880", 1503, (26.0, 43.0), (56.0, 69.0)),
    MachineProfile("CS881", 1504, (33.0, 50.0), (59.0, 73.0)),
)


def scaled_readings(machine: MachineProfile) -> tuple[int, int]:
    now = time.monotonic()
    vmin, vmax = machine.velocity_range
    tmin, tmax = machine.temperature_range

    velocity = (vmin + vmax) / 2 + ((vmax - vmin) / 2) * math.sin(now / 2.7)
    temperature = (tmin + tmax) / 2 + ((tmax - tmin) / 2) * math.cos(now / 3.9)
    velocity += random.uniform(-0.4, 0.4)
    temperature += random.uniform(-0.3, 0.3)

    return max(0, int(velocity * REGISTER_SCALE)), max(0, int(temperature * REGISTER_SCALE))


def coil_payload(start: int, count: int) -> bytes:
    # The JavaFX app reads coils 3..5: running, alarm1, alarm2.
    packed = 0
    for index, address in enumerate(range(start, start + count)):
        if address == 3:
            packed |= 1 << index

    return bytes([1, packed])


def holding_payload(machine: MachineProfile, start: int, count: int) -> bytes:
    velocity, temperature = scaled_readings(machine)
    values_by_address = {
        1: velocity,
        2: temperature,
    }
    registers = [values_by_address.get(address, 0) for address in range(start, start + count)]
    encoded_registers = b"".join(struct.pack(">H", value & 0xFFFF) for value in registers)

    return bytes([len(registers) * 2]) + encoded_registers


def exception_pdu(function_code: int, code: int = 2) -> bytes:
    return bytes([function_code | 0x80, code])


async def handle_client(
    reader: asyncio.StreamReader,
    writer: asyncio.StreamWriter,
    machine: MachineProfile,
) -> None:
    try:
        while True:
            header = await reader.readexactly(7)
            transaction_id, protocol_id, length, unit_id = struct.unpack(">HHHB", header)
            if length < 2:
                break

            pdu = await reader.readexactly(length - 1)
            function_code = pdu[0]

            if protocol_id != 0:
                response_pdu = exception_pdu(function_code, 1)
            elif function_code == 3 and len(pdu) >= 5:
                start, count = struct.unpack(">HH", pdu[1:5])
                response_pdu = bytes([function_code]) + holding_payload(machine, start, count)
            elif function_code == 1 and len(pdu) >= 5:
                start, count = struct.unpack(">HH", pdu[1:5])
                response_pdu = bytes([function_code]) + coil_payload(start, count)
            else:
                response_pdu = exception_pdu(function_code)

            response = (
                struct.pack(">HHHB", transaction_id, 0, len(response_pdu) + 1, unit_id)
                + response_pdu
            )
            writer.write(response)
            await writer.drain()
    except (asyncio.IncompleteReadError, ConnectionResetError, BrokenPipeError):
        pass
    finally:
        writer.close()
        await writer.wait_closed()


async def start_server(host: str, machine: MachineProfile) -> None:
    server = await asyncio.start_server(
        lambda reader, writer: handle_client(reader, writer, machine),
        host,
        machine.port,
    )
    print(f"{machine.name} Modbus responder listening on {host}:{machine.port}", flush=True)
    async with server:
        await server.serve_forever()


def profiles_for_ports(ports: str) -> tuple[MachineProfile, ...]:
    selected_ports = [int(port.strip()) for port in ports.split(",") if port.strip()]
    if len(selected_ports) != len(DEFAULT_PROFILES):
        raise argparse.ArgumentTypeError("expected three comma-separated ports")

    return tuple(
        MachineProfile(
            profile.name,
            port,
            profile.velocity_range,
            profile.temperature_range,
        )
        for profile, port in zip(DEFAULT_PROFILES, selected_ports, strict=True)
    )


async def async_main() -> None:
    parser = argparse.ArgumentParser(description="Run demo Modbus TCP responders for the HMI app.")
    parser.add_argument("--host", default="127.0.0.1", help="listen address, default: 127.0.0.1")
    parser.add_argument(
        "--ports",
        default="1502,1503,1504",
        type=profiles_for_ports,
        help="comma-separated CS879,CS880,CS881 ports, default: 1502,1503,1504",
    )
    args = parser.parse_args()

    await asyncio.gather(*(start_server(args.host, machine) for machine in args.ports))


def main() -> None:
    try:
        asyncio.run(async_main())
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    main()
