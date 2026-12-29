"""Executable V8.1 acceptance examples, with no Google, Android or backend connection."""
from dataclasses import dataclass, replace
import unittest

from model import PLAN


@dataclass(frozen=True)
class VerifiedSnapshot:
    # Fictional IDs only. The real system must populate these from a trusted server response.
    state: str = "ACTIVE"
    bound_to_owner: bool = True
    listed_product: bool = True
    expected_package: bool = True
    acknowledged: bool = False
    current_period: bool = True
    revoked: bool = False
    replaced: bool = False


def entitled(server):
    if server is None or server.revoked or server.replaced:
        return False
    if not (server.bound_to_owner and server.listed_product and server.expected_package):
        return False
    return server.current_period and server.state in {"ACTIVE", "IN_GRACE_PERIOD", "CANCELED"}


def acknowledge_new(server, delivery_persisted):
    return entitled(server) and delivery_persisted and not server.acknowledged


def remaining(server, committed, reserved):
    if not (isinstance(committed, int) and isinstance(reserved, int) and committed >= 0 and reserved >= 0):
        raise ValueError("invalid ledger")
    plan = PLAN["subscriptions"]["pro" if entitled(server) else "free"]
    return max(0, plan["pages_month"] - committed - reserved)


class SubscriptionPolicy(unittest.TestCase):
    def test_only_verified_server_record(self):
        for state in [None, VerifiedSnapshot(expected_package=False), VerifiedSnapshot(bound_to_owner=False),
                      VerifiedSnapshot(listed_product=False), VerifiedSnapshot(replaced=True)]:
            self.assertFalse(entitled(state))
            self.assertFalse(acknowledge_new(state, True))

    def test_pending_expiration_and_payment_failure(self):
        for status in ("PENDING", "EXPIRED", "ON_HOLD", "PAUSED", "UNKNOWN", "PENDING_PURCHASE_CANCELED"):
            self.assertFalse(entitled(VerifiedSnapshot(status)))
        self.assertTrue(entitled(VerifiedSnapshot("IN_GRACE_PERIOD")))
        self.assertTrue(entitled(VerifiedSnapshot("ACTIVE")))

    def test_cancellation_respects_paid_through_date(self):
        canceled = VerifiedSnapshot("CANCELED")
        self.assertTrue(entitled(canceled))
        self.assertFalse(entitled(replace(canceled,current_period=False)))
        self.assertFalse(entitled(replace(canceled,revoked=True)))

    def test_ack_only_after_delivery_and_never_repeat(self):
        purchase = VerifiedSnapshot()
        self.assertFalse(acknowledge_new(purchase,False))
        self.assertTrue(acknowledge_new(purchase,True))
        self.assertFalse(acknowledge_new(replace(purchase,acknowledged=True),True))

    def test_renew_restore_and_loss_do_not_reset_consumption(self):
        paid = VerifiedSnapshot()
        self.assertEqual(remaining(paid,145,3),2)
        self.assertEqual(remaining(replace(paid,acknowledged=True),145,3),2)
        self.assertEqual(remaining(replace(paid,revoked=True),145,3),0)
        self.assertEqual(remaining(None,1,1),3)
        self.assertEqual(remaining(None,5,0),0)
        with self.assertRaises(ValueError):
            remaining(paid,-1,0)


if __name__ == "__main__":
    unittest.main()
