document.addEventListener('DOMContentLoaded', () => {
  const form = document.getElementById('kc-form-login')
  if (!form) return
  document.body.classList.add('signin')
  const brand = document.createElement('header')
  brand.className = 'brand'
  brand.innerHTML = '<b aria-hidden="true"></b>MediCare360'
  const lang = document.createElement('select')
  lang.setAttribute('aria-label', 'Langue / Language')
  lang.add(new Option('FR', 'fr'))
  lang.add(new Option('EN', 'en'))
  brand.append(lang)
  const picture = document.createElement('aside')
  const caption = document.createElement('p')
  picture.append(caption)
  const footer = document.createElement('footer')
  const subtitle = document.createElement('p')
  const title = document.getElementById('kc-page-title')
  title.after(subtitle)
  document.body.append(brand, picture, footer)
  function translate() {
    const en = lang.value === 'en'
    document.documentElement.lang = lang.value
    title.textContent = en ? 'Welcome' : 'Bienvenue'
    subtitle.textContent = en
      ? 'Sign in to your MediCare360 workspace.'
      : 'Connectez-vous à votre espace MediCare360.'
    caption.textContent = en
      ? 'A workspace designed for healthcare professionals.'
      : 'Un espace de travail pensé pour les professionnels de santé.'
    footer.textContent = en
      ? '© MediCare360                       Secured by Keycloak'
      : '© MediCare360                    Connexion sécurisée par Keycloak'
    const user = form.querySelector('#username')
    if (user) {
      user.placeholder = en ? 'Enter your username' : 'Saisissez votre identifiant'
      user.labels[0].textContent = en ? 'Username' : 'Identifiant'
    }
    form.querySelector('label[for=password]').textContent = en ? 'Password' : 'Mot de passe'
    form.querySelector('#password').placeholder = en
      ? 'Enter your password'
      : 'Saisissez votre mot de passe'
    form.querySelector('#kc-login').value = en ? 'Sign in   →' : 'Se connecter   →'
  }
  lang.value = localStorage.getItem('medicare.locale') || 'fr'
  lang.onchange = () => {
    localStorage.setItem('medicare.locale', lang.value)
    translate()
  }
  translate()
})
