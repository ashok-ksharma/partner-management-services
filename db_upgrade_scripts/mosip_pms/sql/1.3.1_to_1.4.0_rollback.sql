\c mosip_pms

-- Restores the Spring Batch 5 sequence name (reverts the Spring Batch 6 rename).
ALTER SEQUENCE IF EXISTS pms.batch_job_instance_seq RENAME TO batch_job_seq;
