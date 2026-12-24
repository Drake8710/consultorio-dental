describe('Acceso al consultorio', () => {
  beforeEach(() => cy.visit('/'));

  it('muestra el formulario de inicio de sesión en español', () => {
    cy.contains('Bienvenida').should('be.visible');
    cy.contains('Inicia sesión con tu usuario y contraseña.').should('be.visible');
    cy.get('form').within(() => {
      cy.get('input').should('have.length.at.least', 2);
      cy.contains('button', 'Iniciar sesión').should('be.visible');
    });
  });

  it('marca usuario y contraseña como obligatorios', () => {
    cy.get('form').within(() => {
      cy.get('input').should('have.length.at.least', 2).then(($inputs) => {
        expect($inputs[0]).to.have.attr('required');
        expect($inputs[1]).to.have.attr('required');
        expect($inputs[0].validity.valueMissing).to.equal(true);
        expect($inputs[1].validity.valueMissing).to.equal(true);
      });
      cy.contains('button', 'Iniciar sesión').click();
    });
    cy.location('pathname').should('eq', '/');
  });
});
