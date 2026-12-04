"""Construit les icônes d'Android et d'iOS à partir de case-2.png (la case) et fond.png (le fond).

Lancer depuis la racine du dépôt : python3 art/icone/construire.py
Refaire tourner ce script après tout changement d'image : les fichiers produits sont suivis par git.
"""

from pathlib import Path

from PIL import Image, ImageDraw

ICI = Path(__file__).resolve().parent
RES = ICI.parent.parent / "natif/androidApp/src/main/res"
IOS = ICI.parent.parent / "natif/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/AppIcon-512@2x.png"

# Taille d'une icône adaptative (108 dp) et d'une icône classique (48 dp) pour chaque densité.
DENSITES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
# Le masque d'Android ne montre que les 72 dp du centre : la case n'en occupe que 68 %, liseré d'or compris.
ECHELLE_ADAPTATIVE = 0.68
# Sur une icône classique ou sur iOS, rien n'est rogné : la case remplit presque tout le carré.
ECHELLE_CLASSIQUE = 0.88


def case() -> Image.Image:
    img = Image.open(ICI / "case-2.png").convert("RGBA")
    # L'intérieur de la case sort du générateur à peine transparent (alpha ≈ 251) : on le rend plein.
    alpha = img.getchannel("A").point(lambda a: 255 if a >= 240 else a)
    img.putalpha(alpha)
    return img


def fond() -> Image.Image:
    return Image.open(ICI / "fond.png").convert("RGBA")


def poser(cote: int, echelle: float, dessous: Image.Image | None) -> Image.Image:
    base = dessous.resize((cote, cote), Image.LANCZOS) if dessous else Image.new("RGBA", (cote, cote), (0, 0, 0, 0))
    taille = round(cote * echelle)
    c = case().resize((taille, taille), Image.LANCZOS)
    base.alpha_composite(c, ((cote - taille) // 2, (cote - taille) // 2))
    return base


def masque(cote: int, rond: bool) -> Image.Image:
    grand = cote * 4
    m = Image.new("L", (grand, grand), 0)
    d = ImageDraw.Draw(m)
    if rond:
        d.ellipse((0, 0, grand - 1, grand - 1), fill=255)
    else:
        d.rounded_rectangle((0, 0, grand - 1, grand - 1), radius=grand * 0.18, fill=255)
    return m.resize((cote, cote), Image.LANCZOS)


def webp(img: Image.Image, chemin: Path) -> None:
    chemin.parent.mkdir(parents=True, exist_ok=True)
    img.save(chemin, "WEBP", quality=92, method=6)


def main() -> None:
    for nom, facteur in DENSITES.items():
        dossier = RES / f"mipmap-{nom}"
        adaptatif = round(108 * facteur)
        webp(poser(adaptatif, ECHELLE_ADAPTATIVE, None), dossier / "ic_launcher_foreground.webp")
        webp(fond().resize((adaptatif, adaptatif), Image.LANCZOS).convert("RGB"), dossier / "ic_launcher_background.webp")
        classique = round(48 * facteur)
        for fichier, rond in (("ic_launcher.webp", False), ("ic_launcher_round.webp", True)):
            img = poser(classique, ECHELLE_CLASSIQUE, fond())
            img.putalpha(masque(classique, rond))
            webp(img, dossier / fichier)
    poser(1024, ECHELLE_CLASSIQUE, fond()).convert("RGB").save(IOS, "PNG", optimize=True)


if __name__ == "__main__":
    main()
