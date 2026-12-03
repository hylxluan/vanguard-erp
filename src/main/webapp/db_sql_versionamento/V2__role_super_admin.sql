INSERT INTO role(
	id, acesso)
	VALUES (nextval('seq_role'), 'ROLE_SUPER_ADMIN');

INSERT INTO public.role_usuario(
	id, acesso_id, usuario_id)
	VALUES (nextval('seq_role_usuario'), (select id from role where acesso = 'ROLE_SUPER_ADMIN'), 1);
