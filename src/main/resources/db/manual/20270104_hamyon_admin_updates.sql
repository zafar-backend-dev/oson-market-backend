BEGIN;

ALTER TABLE public.hamyon_payment_attempts ADD COLUMN updated_at timestamptz;

CREATE FUNCTION public.mark_hamyon_admin_update() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public AS $$
BEGIN
    IF ROW(NEW.state, NEW.provider_status, NEW.confirmed_at) IS DISTINCT FROM
       ROW(OLD.state, OLD.provider_status, OLD.confirmed_at) THEN
        NEW.updated_at := clock_timestamp();
    END IF;
    RETURN NEW;
END
$$;

CREATE TRIGGER hamyon_admin_update
BEFORE UPDATE OF state, provider_status, confirmed_at ON public.hamyon_payment_attempts
FOR EACH ROW EXECUTE FUNCTION public.mark_hamyon_admin_update();

COMMIT;
