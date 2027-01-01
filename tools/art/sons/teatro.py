"""Teatro de Papelao: pagina, papelao, cortina, corrente e plateia."""
import numpy as np

from base import flesh, slam, swing_paper
from materia import links
from som import *


def rustle(v, dur, count, late=1.2): return v.scatter([v.snap(900, 7500, .02, .006), v.snap(500, 3600, .03, .009), v.snap(1800, 9000, .012, .004)], dur, count, late, 5, .4)
def board(v, semi=0): return mix((src('tronco2', 0, .4, -3 + semi + v.near(1)), 0), (bp(src('abafado', 0, .3, 5 + semi), 120, 3200), -1), (bp(src('palma', 0, .2, -9 + semi), 200, 5200), -3))


def page_flip(v): return v.room(mix((v.air(v.about(.18), 900, 7200, .5, 1.8), 0), (rustle(v, .16, 16, .9), -1), (bp(src('palma', 0, .07, -2), 800, 7000), -5, .13)), .14, -21)


def stage_bell(v):
    """O sininho de bastidor. Uma nota so: a melodia vem da skill."""
    return v.room(v.ring([(1318.5, .5, 1), (2637, .28, .55), (3956, .16, .4), (5600, .09, .25)], 1.1), .7, -14, 8000)


def paper_clone(v):
    """Mais um dele sai do papel."""
    return v.room(mix((v.air(.3, 500, 6000, .25, 1.6), 0), (rustle(v, .22, 22), -2), (board(v, 4), -4, .03)), .25, -18)


def poof(v): return v.room(mix((v.snap(250, 3600, .16, .045), 0), (v.air(.5, 250, 3000, .08, 1.4), -2), (rustle(v, .5, 20), -6, .04)), .35, -16)
def hidden(v): return v.room(mix((rustle(v, .3, 30), 0), (env(whoosh_rev(src('sopro2', 0, .3, 2), .28), (0, 1)), -2), (poof(v), -3, .24)), .3, -17)


def paper_kick(v): return v.room(mix((v.air(.45, 300, 4600, .2, 1.5), 0), (board(v, -2), 0), (flesh(v, -2), -3), (rustle(v, .35, 26), -4, .02)), .3, -17)
def true_kick(v): return v.room(mix((punch(src('tapa3', 0, .4, -7)), 0), (flesh(v, -4), 0), (board(v, -5), -2), (drive(src('bumbo', 0, .7, 3), 2.4), -5), (dec(src('prato_curto', 0, .9, 0), .25), -9)), .5, -15)


def cast_up(v):
    """Uma figura de papelao levanta do chao do palco."""
    return v.room(mix((env(norm(src('catraca', .1, .2, 5)), (0, 1), (.2, .3)), -7), (rustle(v, .18, 14), -3), (board(v, 3), 0, .1)), .2, -19)


def board_break(v): return v.room(mix((board(v, -2), 0), (src('estalo', 0, .25, -7), -3, .01), (src('rangido2', 1.2, .25, -3), -8), (rustle(v, .4, 40), -2, .01), (src('madeira2', 0, .1, -9), -4, .05)), .3, -17)
def board_rise(v): return v.room(mix((env(creaky(v, .4), (0, .3), (.35, 1), (.4, 0)), -5), (rustle(v, .3, 18), -4), (board(v, -4), 0, .24)), .3, -18)
def creaky(v, dur): return norm(hp(long('rangido2', dur, 1, 5, start=.4), 200))


def board_fall(v):
    """A parede inteira tomba."""
    return v.room(mix((env(creaky(v, .45), (0, .2), (.4, 1), (.45, 0)), -6), (env(v.air(.45, 200, 2600, .85, 1.8), (0, 1)), -3), (board(v, -8), 1, .42), (bp(src('tapa2', 0, .5, -10), 120, 5000), 0, .42), (rustle(v, .5, 30), -6, .44)), .4, -16)


def lie_mark(v): return v.room(mix((v.ring([(1760, .22, 1), (2217, .2, .8), (3520, .1, .4)], .5), 0), (rustle(v, .1, 8), -5)), .5, -15, 7000)


def truth(v):
    """A mentira e cobrada: a pancada de verdade, com a conta junto."""
    coin = v.scatter([v.ring([(3100, .07, 1), (4700, .05, .7)], .2), v.ring([(3600, .06, 1), (5300, .05, .6)], .2)], .4, 10, 1.5, 3, .4)
    return v.room(mix((true_kick(v), 0), (board_break(v), -5), (coin, -12, .05)), .5, -15)


def sign_up(v): return v.room(mix((board_rise(v), 0), (stage_bell(v), -7, .25)), .4, -16)


def curtain(v):
    """A cortina cai, pesada, e os refletores ligam um por um."""
    cloth = env(norm(bp(long('mar_tambor', 1.1, -5), 150, 3600)), (0, .2), (.5, 1), (1.1, 0))
    return v.room(mix((cloth, 0), (env(v.air(1.0, 160, 2600, .6, 1.4), (0, 1)), -2), (src('abafado', 0, .6, -5), 1, .85), *[(mix((src('ferro2', 0, .2, -2 + i), 0), (v.snap(1500, 7000, .02, .005), 0)), -6, 1.0 + .16 * i) for i in range(3)]), .8, -14, 3600)


def sun_chain(v): return v.room(mix((links(v, 1.1, 46, -3), 0), (env(norm(src('catraca', 0, 1.1, -3)), (0, 1), (1.1, .5)), -5), (src('ferro', 0, .8, -5), -3, 1.05)), .6, -15)


def sun_fall(v):
    """O sol de papelao despenca com corrente e tudo."""
    return v.room(mix((links(v, .5, 24, -2), -6), (board(v, -10), 0, .02), (dec(src('ferro', 0, 1.2, -7), .3), -2, .02), (slam(v), -3, .02), (rustle(v, .7, 36), -7, .06)), .6, -14)


def stage_launch(v): return v.room(mix((env(v.air(.7, 200, 5600, .35, 1.5), (0, 1)), 0), (env(src('flexa2', 0, .6, 0), (0, 0), (.05, 1), (.55, 0)), -13), (rustle(v, .3, 16), -6)), .5, -14)


def clap(v, count, dur, crowd=1):
    hands = [hp(src('palma', 0, .16, s), 300) for s in (-3, -1, 1, 3)]
    return v.scatter(hands, dur, count, .9, 3, .5)


def applause(v):
    """A plateia."""
    return v.room(mix((env(clap(v, 170, 2.2), (0, .2), (.35, 1), (1.3, .8), (2.2, 0)), 0), (env(bp(long('coral', 2, 5, 7), 500, 3000), (0, 0), (.4, 1), (1.8, 0)), -16)), 1.1, -9, 5200)


def paper_bounce(v): return v.room(mix((board(v, 2), 0), (v.air(.35, 400, 4200, .2), -2), (src('flexa', 0, .3, 3), -18)), .25, -18)


def teatro_charge(v):
    """O rufo de caixa antes do numero."""
    roll = norm(hp(long('caixa_rufo', 2.45, 0), 120))
    return v.room(mix((env(roll, (0, .15), (1.3, .45), (2.4, 1), (2.45, 0)), 0), (env(src('rufo', 0, 2.45, -1), (0, .1), (2.4, 1), (2.45, 0)), -5), (env(fit(src('prato_sobe', 0, 4, 0), n_(2.45)), (0, 0), (2.4, 1)), -12)), .7, -13)


def teatro_awaken(v):
    """Pratada, cortina aberta, e a casa vem abaixo."""
    return v.room(mix((src('prato', 0, 3.5, 0), -3), (drive(src('bumbo', 0, 2, 0), 2.4), 0), (fade(src('estouro', 0, 1, -2), .5), -3), (board(v, -8), -1), (rustle(v, 1.2, 90), -7), (applause(v), -3, .3), (v.sub(110, 40, .9, .24, 3), -3)), 1.2, -12)


SOUNDS = {
    'page_flip': (page_flip, 3, -21), 'stage_bell': (stage_bell, 1, -19), 'paper_clone': (paper_clone, 2, -18), 'poof': (poof, 2, -18), 'hidden': (hidden, 1, -18), 'paper_kick': (paper_kick, 1, -16.5), 'true_kick': (true_kick, 2, -13.5),
    'cast_up': (cast_up, 3, -19.5), 'board_break': (board_break, 2, -16.5), 'board_rise': (board_rise, 1, -17.5), 'board_fall': (board_fall, 1, -14.5), 'lie_mark': (lie_mark, 1, -22), 'truth': (truth, 2, -13), 'sign_up': (sign_up, 1, -18),
    'curtain': (curtain, 1, -14.5), 'sun_chain': (sun_chain, 1, -17.5), 'sun_fall': (sun_fall, 1, -12.5), 'stage_launch': (stage_launch, 1, -16.5), 'applause': (applause, 1, -17), 'paper_bounce': (paper_bounce, 2, -18.5),
    'teatro_awaken': (teatro_awaken, 1, -9.5), 'teatro_charge': (teatro_charge, 1, -15),
}
