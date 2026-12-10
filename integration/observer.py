"""Loopback-only vanilla protocol observer for the disposable Paper smoke server."""
import io
import json
import socket
import struct
import uuid


def varint(n):
    n &= 0xffffffff
    result = bytearray()
    while n >= 128:
        result.append((n & 127) | 128)
        n >>= 7
    result.append(n)
    return bytes(result)


def readint(f):
    n = 0
    for i in range(5):
        b = f.read(1)
        if not b:
            raise EOFError
        n |= (b[0] & 127) << (7*i)
        if b[0] < 128:
            return n
    raise ValueError("Invalid packet length")


def string(s):
    b = s.encode()
    return varint(len(b)) + b


def send(sock, packet, data=b''):
    frame = varint(packet) + data
    sock.sendall(varint(len(frame)) + frame)


def receive(f):
    length = readint(f)
    if not 0 < length < 32*1024*1024:
        raise ValueError("Bad packet length")
    frame = io.BytesIO(f.read(length))
    return readint(frame), frame


def connect(port, version, intent):
    sock = socket.create_connection(('127.0.0.1', port), 20)
    send(sock, 0, varint(version)+string('localhost')+struct.pack('>H',port)+varint(intent))
    return sock


def observe(port, ids):
    with connect(port, -1, 1) as sock, sock.makefile('rb') as f:
        send(sock, 0)
        _, frame = receive(f)
        info = json.loads(frame.read(readint(frame)))
    protocol = info['version']['protocol']
    with connect(port, protocol, 2) as sock, sock.makefile('rb') as f:
        state = 'login'
        def table(direction):
            return ids[state][direction]
        def reply(name, data=b''):
            send(sock, table('serverbound')['minecraft:'+name]['protocol_id'], data)
        reply('hello',string('OreObserver')+uuid.UUID('00000000-0000-4000-8000-000000000033').bytes)
        while True:
            pid, frame = receive(f)
            name = next(k.split(':')[-1] for k,v in table('clientbound').items() if v['protocol_id']==pid)
            if name in ('disconnect','login_disconnect'):
                raise RuntimeError('Disconnected in '+state+': '+repr(frame.read(256)))
            if state=='login' and name=='apply_options':
                reply('options_applied')
            elif state=='login' and name=='login_finished':
                reply('login_acknowledged')
                state='configuration'
            elif state=='configuration' and name=='select_known_packs':
                reply('select_known_packs',varint(0))
            elif state=='configuration' and name=='code_of_conduct':
                reply('accept_code_of_conduct')
            elif state=='configuration' and name=='finish_configuration':
                reply('finish_configuration')
                state='play'
            elif name=='keep_alive':
                reply('keep_alive',frame.read())
            elif name=='ping':
                reply('pong',frame.read())
            elif state=='play' and name=='player_position':
                teleport_id=readint(frame)
                position=frame.read(24)
                frame.read(24)  # velocity
                angles=frame.read(8)
                ack=varint(teleport_id)
                if ids.get('teleport_ack_has_position',False):
                    ack+=position+angles
                reply('accept_teleportation',ack)
                if 'minecraft:player_loaded' in table('serverbound'):
                    reply('player_loaded')
                # Take a small step after teleport confirmation, like a real player.
                x,y,z=struct.unpack('>ddd',position)
                reply('move_player_pos_rot',struct.pack('>dddffB',x+.08,y,z,-90.0,0.0,1))
                reply('client_tick_end')
            elif state=='play' and name=='chunk_batch_finished':
                reply('chunk_batch_received',struct.pack('>f',20.0))


if __name__=='__main__':
    import sys
    from pathlib import Path
    try:
        observe(int(sys.argv[1]),json.loads(Path(sys.argv[2]).read_text()))
    except EOFError:
        pass  # The fixture stops its private server after recording the result.
