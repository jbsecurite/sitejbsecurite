# JB Sécurité – Front office (Spring Boot + Thymeleaf)

Portage du site vitrine statique (`front-office-app`) vers une application Spring Boot
servant les mêmes pages avec Thymeleaf, en éliminant la duplication du header/footer
entre les pages. Le rendu HTML final est identique (au byte près, en dehors du
déplacement d'un commentaire et des inclusions de fragments) au site statique d'origine.

## Lancer le projet

```bash
mvn spring-boot:run
```

L'application démarre sur `http://localhost:8080` (port configurable dans
`src/main/resources/application.properties`).

Pour construire un jar exécutable :

```bash
mvn -DskipTests package
java -jar target/front-office-0.0.1-SNAPSHOT.jar
```

## Structure

```
src/main/java/fr/jbsecurite/frontoffice/
  FrontOfficeApplication.java   Point d'entrée Spring Boot
  PageController.java           Mappe /, /index.html, /nos-prestations.html,
                                 /notre-equipe.html, /devis-contact.html,
                                 /mentions-legales.html (retourne juste le nom de
                                 vue sans extension, ex: "index" -> templates/index.html)

src/main/resources/
  application.properties
  static/                       Copie conforme de front-office-app/assets/ +
                                 hdr-1440.png, hdr-1440-b.png, hdr-390.png,
                                 hdr-390-b.png, map.png (servis à la racine "/")
  templates/
    fragments/
      header.html               th:fragment="header" : <header> + menu mobile
                                 (drawer-overlay + drawer), identique sur les 6 pages
      footer.html                th:fragment="footer" : <footer> + bouton "totop" +
                                 lien d'astreinte flottant "fcall", identique sur les 6 pages
      head-assets.html           th:fragment="assets" : preconnect, polices Google Fonts,
                                 favicon, theme-color, <link rel="stylesheet"> vers
                                 assets/css/style.css et <script src="assets/js/main.js">
                                 (tout ce qui est commun au <head>, hors <title> et
                                 <meta name="description"> qui restent propres à chaque page)
    index.html, nos-prestations.html, notre-equipe.html, devis-contact.html,
    mentions-legales.html        Contenu spécifique de chaque page, header/footer/head
                                 remplacés par des inclusions de fragments
                                 (th:replace="~{fragments/... :: ...}")
    error/404.html               Page 404 personnalisée, résolue automatiquement par
                                 Spring Boot (BasicErrorController) pour toute route
                                 inconnue, en réutilisant les mêmes fragments
```

## Pourquoi les URLs gardent l'extension .html

Les liens internes du site (`href="nos-prestations.html"`, `src="assets/css/style.css"`,
etc.) sont des chemins **relatifs**, et `assets/js/main.js` détermine la page active en lisant
`location.pathname` (voir `currentFile()` et la logique `data-nav` / `.is-active`). Pour que
ce mécanisme continue de fonctionner sans aucune modification de `main.js`, les contrôleurs
exposent exactement les mêmes chemins qu'avant (`/index.html`, `/nos-prestations.html`, …) et
les assets sont servis depuis `src/main/resources/static/` à la racine du site. Aucun
attribut `href`/`src`/`data-*` n'a été modifié dans le HTML porté.

## Ce qui reste géré côté client, sans rien à faire côté Spring

- Les **query strings** (`?filtre=gardiennage`, `?filtre=evenementiel`, `?filtre=cynophile`,
  `?filtre=protection`, `?urgence=1`) sont lues et appliquées par `main.js` au chargement de
  la page ; Spring ne les interprète pas et n'a pas besoin de les connaître.
- Les **ancres** (`#deontologie`, `#postuler`, `#methodologie`, `#habilitations`, `#galerie`,
  …) sont des ancres HTML/JS classiques, gérées par le navigateur et par `main.js`.
- Le **formulaire de devis** (`devis-contact.html`) reste une simulation côté client
  (`submitForm()` dans `main.js`) : aucun endpoint serveur n'a été créé pour le traiter,
  ce n'est pas dans le périmètre de ce portage.

## Fichiers non modifiés

`assets/css/style.css` et `assets/js/main.js` sont copiés tels quels dans
`src/main/resources/static/assets/`, sans aucune retouche.
