BEGIN;
INSERT INTO languages(code,enabled) VALUES ('uz',true),('ru',true) ON CONFLICT DO NOTHING;
INSERT INTO products(id,slug,status) VALUES ('10000000-0000-0000-0000-000000000001','fixture-1','ACTIVE'),
('10000000-0000-0000-0000-000000000002','fixture-2','ACTIVE'),
('10000000-0000-0000-0000-000000000003','fixture-3','ACTIVE'),
('10000000-0000-0000-0000-000000000004','fixture-4','ACTIVE'),
('10000000-0000-0000-0000-000000000005','fixture-5','ACTIVE'),
('10000000-0000-0000-0000-000000000006','fixture-6','ACTIVE'),
('10000000-0000-0000-0000-000000000007','fixture-7','ACTIVE'),
('10000000-0000-0000-0000-000000000008','fixture-8','ACTIVE'),
('10000000-0000-0000-0000-000000000009','fixture-9','ACTIVE'),
('10000000-0000-0000-0000-000000000010','fixture-10','ACTIVE'),
('10000000-0000-0000-0000-000000000011','fixture-11','ACTIVE'),
('10000000-0000-0000-0000-000000000012','fixture-12','ACTIVE'),
('10000000-0000-0000-0000-000000000013','fixture-13','ACTIVE'),
('10000000-0000-0000-0000-000000000014','fixture-14','DRAFT'),
('10000000-0000-0000-0000-000000000015','fixture-15','ACTIVE');
INSERT INTO product_translations(product_id,language_code,title) VALUES ('10000000-0000-0000-0000-000000000001','uz','Qishki ajoyib kurtkalar'),
('10000000-0000-0000-0000-000000000002','uz','Yangi kurtkalar'),
('10000000-0000-0000-0000-000000000003','uz','Erkaklar uchun kurtka'),
('10000000-0000-0000-0000-000000000004','uz','Qishki erkaklar kurtkasi'),
('10000000-0000-0000-0000-000000000005','uz','Dunyodagi yagona parfum'),
('10000000-0000-0000-0000-000000000006','uz','Ayollar uchun atir'),
('10000000-0000-0000-0000-000000000007','uz','Erkaklar kurtkasi'),
('10000000-0000-0000-0000-000000000008','uz','Nike kepkasi'),
('10000000-0000-0000-0000-000000000009','uz','Levi''s 511 Slim Fit'),
('10000000-0000-0000-0000-000000000010','uz','Bluetooth quloqchin'),
('10000000-0000-0000-0000-000000000011','uz','Samsung Galaxy'),
('10000000-0000-0000-0000-000000000012','uz','Qora rangli XL kurtka'),
('10000000-0000-0000-0000-000000000013','uz','Jigarrang charm kurtka'),
('10000000-0000-0000-0000-000000000014','uz','Private obelisk'),
('10000000-0000-0000-0000-000000000015','uz','Unrelated copper spoon');
CREATE TEMP TABLE smart_search_cases(query text, product_id uuid);
INSERT INTO smart_search_cases VALUES ('kurtks','10000000-0000-0000-0000-000000000001'),
('kurta','10000000-0000-0000-0000-000000000002'),
('kurtk','10000000-0000-0000-0000-000000000003'),
('erkak qish','10000000-0000-0000-0000-000000000004'),
('dunyo parfum','10000000-0000-0000-0000-000000000005'),
('dunyo parfm','10000000-0000-0000-0000-000000000005'),
('ayol parfum','10000000-0000-0000-0000-000000000006'),
('мужская куртка','10000000-0000-0000-0000-000000000007'),
('эркак куртка','10000000-0000-0000-0000-000000000007'),
('nayk kepka','10000000-0000-0000-0000-000000000008'),
('levis 511','10000000-0000-0000-0000-000000000009'),
('blutuz naushnik','10000000-0000-0000-0000-000000000010'),
('samsng galxy','10000000-0000-0000-0000-000000000011'),
('kurtka xl qora','10000000-0000-0000-0000-000000000012'),
('charm jigar','10000000-0000-0000-0000-000000000013'),
('galxay samsng','10000000-0000-0000-0000-000000000011');
DO $$ DECLARE test record; BEGIN
  FOR test IN SELECT * FROM smart_search_cases LOOP
    IF NOT EXISTS (SELECT FROM catalog_search_find(test.query,50,0) r WHERE r.product_id=test.product_id AND r.exact_match)
      THEN RAISE EXCEPTION 'Missing complete match for %',test.query; END IF;
  END LOOP;
END $$;
INSERT INTO brands(id,name,active) VALUES ('10000000-0000-0000-0000-000000000101','Quantumbrand',true);
UPDATE products SET brand_id='10000000-0000-0000-0000-000000000101' WHERE id='10000000-0000-0000-0000-000000000011';
UPDATE product_translations SET description='aerogel' WHERE product_id='10000000-0000-0000-0000-000000000011';
INSERT INTO categories(id,slug,active) VALUES ('10000000-0000-0000-0000-000000000102','optics-root',true);
INSERT INTO categories(id,slug,parent_id,active) VALUES ('10000000-0000-0000-0000-000000000103','phones-leaf','10000000-0000-0000-0000-000000000102',true);
INSERT INTO product_categories(product_id,category_id) VALUES ('10000000-0000-0000-0000-000000000011','10000000-0000-0000-0000-000000000103');
INSERT INTO category_translations(category_id,language_code,name) VALUES ('10000000-0000-0000-0000-000000000102','uz','Teleskop');
INSERT INTO attributes(id,code,is_filterable) VALUES ('10000000-0000-0000-0000-000000000104','material',true),('10000000-0000-0000-0000-000000000105','internal',false);
INSERT INTO product_attributes(product_id,attribute_id,value_text) VALUES
  ('10000000-0000-0000-0000-000000000011','10000000-0000-0000-0000-000000000104','carbonfiber'),('10000000-0000-0000-0000-000000000011','10000000-0000-0000-0000-000000000105','privatelabel');
INSERT INTO product_variants(id,product_id,sku,barcode,status) VALUES
  ('10000000-0000-0000-0000-000000000106','10000000-0000-0000-0000-000000000011','MODEL-427','029343744225','ACTIVE'),
  ('10000000-0000-0000-0000-000000000107','10000000-0000-0000-0000-000000000011','HIDDEN-328','123443883332','DRAFT');
INSERT INTO product_translations(product_id,language_code,title)
VALUES ('10000000-0000-0000-0000-000000000011','ru','Смартфон Самсунг');
INSERT INTO attribute_options(id,attribute_id,code)
VALUES ('10000000-0000-0000-0000-000000000108','10000000-0000-0000-0000-000000000104','durablefiber');
INSERT INTO product_variant_options(variant_id,attribute_id,option_id)
VALUES ('10000000-0000-0000-0000-000000000106','10000000-0000-0000-0000-000000000104','10000000-0000-0000-0000-000000000108');
DO $$ BEGIN
 IF NOT EXISTS(SELECT FROM catalog_search_find('029343744225 teleskop quantumbrand aerogel carbonfiber samsng',50,0) WHERE exact_match)
 THEN RAISE EXCEPTION 'Public field combination failed'; END IF;
 IF NOT EXISTS(SELECT FROM catalog_search_find('смартфон durablefiber model427',50,0) WHERE exact_match)
 THEN RAISE EXCEPTION 'Russian title, variant option and compact SKU failed'; END IF;
 IF EXISTS(SELECT FROM catalog_search_find('privatelabel',50,0))
 OR EXISTS(SELECT FROM catalog_search_find('123443883332',50,0))
 OR EXISTS(SELECT FROM catalog_search_find('obelisk',50,0))
 THEN RAISE EXCEPTION 'Hidden data leaked'; END IF;
 IF (SELECT product_id FROM catalog_search_find('dunyodagi yagona parfum',1,0)) IS DISTINCT FROM '10000000-0000-0000-0000-000000000005'::uuid
 THEN RAISE EXCEPTION 'Title relevance failed'; END IF;
 IF (SELECT count(*) FROM catalog_search_find('kurtka',2,0))<>2
 OR EXISTS (SELECT product_id FROM catalog_search_find('kurtka',2,0) INTERSECT SELECT product_id FROM catalog_search_find('kurtka',2,2))
 THEN RAISE EXCEPTION 'Pagination failed'; END IF;
 IF (SELECT correction FROM catalog_search_find('samsng galxy',1,0)) IS DISTINCT FROM 'samsung galaxy'
 THEN RAISE EXCEPTION 'Typo suggestion failed'; END IF;
 IF EXISTS(SELECT FROM catalog_search_find('quasarunrelated',50,0))
 THEN RAISE EXCEPTION 'Unrelated query matched'; END IF;
END $$;
UPDATE categories SET active=false WHERE id='10000000-0000-0000-0000-000000000102';
DO $$ BEGIN
 IF EXISTS(SELECT FROM catalog_search_find('samsung',50,0))
 THEN RAISE EXCEPTION 'Hidden ancestor failed'; END IF;
END $$;
UPDATE categories SET active=true WHERE id='10000000-0000-0000-0000-000000000102';
UPDATE brands SET name='Renamedbrand' WHERE id='10000000-0000-0000-0000-000000000101';
UPDATE product_variants SET sku='REPLACED-523' WHERE id='10000000-0000-0000-0000-000000000106';
DO $$ BEGIN
 IF NOT EXISTS(SELECT FROM catalog_search_find('renamedbrand replaced 523',50,0) WHERE exact_match)
 OR EXISTS(SELECT FROM catalog_search_find('quantumbrand',50,0))
 THEN RAISE EXCEPTION 'Automatic refresh failed'; END IF;
END $$;
SET LOCAL session_replication_role=replica;
INSERT INTO products(id,slug,status)
 SELECT md5('smartfixture'||n)::uuid,'sample-product-'||n,'ACTIVE' FROM generate_series(1,10000) n;
INSERT INTO product_translations(product_id,language_code,title,description)
 SELECT md5('smartfixture'||n)::uuid,'uz','Sample product '||n,'Universal adapter charger copper lightweight accessory'
 FROM generate_series(1,10000) n;
SET LOCAL session_replication_role=origin;
SELECT catalog_search_refresh();
ANALYZE catalog_search_terms;
ANALYZE catalog_search_documents;
DO $$ DECLARE begin_at timestamptz; elapsed numeric; BEGIN
 begin_at:=clock_timestamp();
 PERFORM * FROM catalog_search_find('samsng galxy renamedbrand',21,0);
 elapsed:=extract(epoch FROM clock_timestamp()-begin_at)*1000;
 RAISE NOTICE 'Selective fuzzy search on 10015 products: % ms',round(elapsed,2);
 begin_at:=clock_timestamp();
 PERFORM * FROM catalog_search_find('universal adapter',21,0);
 elapsed:=extract(epoch FROM clock_timestamp()-begin_at)*1000;
 RAISE NOTICE 'Broad exact search on 10015 products: % ms',round(elapsed,2);
END $$;
ROLLBACK;
