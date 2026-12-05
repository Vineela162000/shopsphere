import json
import urllib.request

import pendulum
from airflow.sdk import dag, task

# Your Spring Boot app, seen from inside the Airflow Docker container
SHOPSPHERE = "http://host.docker.internal:8080"


def post(path):
    """Send a POST request to ShopSphere and return the JSON answer."""
    request = urllib.request.Request(SHOPSPHERE + path, method="POST")
    with urllib.request.urlopen(request) as response:
        return json.load(response)


@dag(
    schedule="0 1 * * *",                      # every night at 1 am (the cron you learned)
    start_date=pendulum.datetime(2026, 12, 1, tz="America/New_York"),
    catchup=False,                             # don't run for past days
    tags=["shopsphere"],
)
def shopsphere_nightly():

    @task(retries=2)                           # if it fails, try 2 more times
    def run_etl():
        result = post("/api/etl/daily-sales")
        print("ETL result:", result)
        if result["status"] != "PASSED":       # data quality failed → stop here, don't run the rules
            raise ValueError(f"Data quality checks failed: {result}")
        return result["daysLoaded"]

    @task()
    def run_surveillance(days_loaded):
        new_alerts = post("/api/surveillance/run")
        print(f"ETL loaded {days_loaded} days. New alerts per rule: {new_alerts}")

    run_surveillance(run_etl())                # the order: ETL first, then the rules


shopsphere_nightly()